-- Migration: 20260924170000_production_attendance_system.sql
-- Production Attendance System: 30s Window + 5s Network Grace, GPS Geofencing (100m), and 10-Minute CR Manual Override Window.

-- 1. Update attendance_sessions columns and constraints
alter table public.attendance_sessions
  add column if not exists session_code text,
  add column if not exists override_deadline timestamptz,
  add column if not exists duration_seconds int not null default 30,
  add column if not exists grace_seconds int not null default 5;

-- Update status constraint to include 'created'
alter table public.attendance_sessions
  drop constraint if exists attendance_sessions_status_check;

alter table public.attendance_sessions
  add constraint attendance_sessions_status_check
  check (status in ('created', 'active', 'closed', 'expired', 'cancelled', 'finalized'));

-- Ensure index for fast lookup by code
drop index if exists public.attendance_sessions_code_active_idx;
create index if not exists attendance_sessions_code_active_idx
  on public.attendance_sessions(session_code, status);

-- 2. Update attendance_records columns
alter table public.attendance_records
  add column if not exists distance_meters double precision,
  add column if not exists override_reason text;

-- ─────────────────────────────────────────────────────────────────────────────
-- Helper: Calculate Haversine Distance in meters
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function private.haversine_distance(
  lat1 double precision,
  lon1 double precision,
  lat2 double precision,
  lon2 double precision
)
returns double precision
language plpgsql
immutable
as $$
declare
  r double precision := 6371000.0; -- Earth radius in meters
  dlat double precision;
  dlon double precision;
  a double precision;
  c double precision;
begin
  if lat1 is null or lon1 is null or lat2 is null or lon2 is null then
    return null;
  end if;

  dlat := radians(lat2 - lat1);
  dlon := radians(lon2 - lon1);

  a := sin(dlat / 2.0)^2 + cos(radians(lat1)) * cos(radians(lat2)) * sin(dlon / 2.0)^2;
  c := 2.0 * asin(sqrt(least(1.0, greatest(0.0, a))));

  return r * c;
end;
$$;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 1: create_attendance_session (CR / Staff)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.create_attendance_session(uuid, uuid, uuid, double precision, double precision, double precision, uuid, uuid);
create or replace function public.create_attendance_session(
  p_subject_id uuid,
  p_class_id uuid,
  p_shift_id uuid,
  p_latitude double precision,
  p_longitude double precision,
  p_radius_meters double precision default 100.0,
  p_group_id uuid default null,
  p_timetable_id uuid default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_session_id uuid;
  v_code text;
  v_attempts int := 0;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  -- Validate location coordinates
  if p_latitude is null or p_longitude is null then
    return jsonb_build_object(
      'success', false,
      'code', 'LOCATION_REQUIRED',
      'message', 'CR GPS location is required to create a geofenced attendance session.'
    );
  end if;

  -- Generate unique 6-digit numeric code
  loop
    v_code := lpad((floor(random() * 900000) + 100000)::text, 6, '0');
    exit when not exists (
      select 1 from public.attendance_sessions
      where session_code = v_code
        and status in ('created', 'active')
    );
    v_attempts := v_attempts + 1;
    if v_attempts > 20 then
      raise exception 'failed to generate unique session code' using errcode = '54000';
    end if;
  end loop;

  -- Insert session in 'created' status (timer not yet running)
  insert into public.attendance_sessions (
    subject_id,
    class_id,
    shift_id,
    group_id,
    timetable_id,
    created_by,
    started_at,
    expires_at,
    status,
    latitude,
    longitude,
    radius_meters,
    session_code,
    duration_seconds,
    grace_seconds
  ) values (
    p_subject_id,
    p_class_id,
    p_shift_id,
    p_group_id,
    p_timetable_id,
    v_user_id,
    statement_timestamp(),
    statement_timestamp() + interval '1 hour', -- placeholder until timer starts
    'created',
    p_latitude,
    p_longitude,
    coalesce(p_radius_meters, 100.0),
    v_code,
    30,
    5
  )
  returning id into v_session_id;

  return jsonb_build_object(
    'success', true,
    'session_id', v_session_id,
    'session_code', v_code,
    'status', 'created',
    'radius_meters', coalesce(p_radius_meters, 100.0),
    'message', 'Session created. Announce the code to students and tap Start Timer.'
  );
end;
$$;

revoke all on function public.create_attendance_session from public;
grant execute on function public.create_attendance_session to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 2: start_attendance_timer (CR starts 30s timer + 5s grace + 10m override)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.start_attendance_timer(uuid);
create or replace function public.start_attendance_timer(
  p_session_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_now timestamptz := statement_timestamp();
  v_session public.attendance_sessions;
  v_duration int;
  v_grace int;
  v_expires_at timestamptz;
  v_override_deadline timestamptz;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select * into v_session
  from public.attendance_sessions
  where id = p_session_id
  for update;

  if not found then
    return jsonb_build_object(
      'success', false,
      'code', 'SESSION_NOT_FOUND',
      'message', 'Attendance session not found.'
    );
  end if;

  if v_session.created_by <> v_user_id and not exists (
    select 1 from public.profiles
    where id = v_user_id and role in ('teacher', 'admin')
  ) then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'You are not authorized to start this session.'
    );
  end if;

  if v_session.status <> 'created' then
    return jsonb_build_object(
      'success', false,
      'code', 'INVALID_STATUS',
      'message', 'Timer has already been started or session is closed.'
    );
  end if;

  v_duration := coalesce(v_session.duration_seconds, 30);
  v_grace := coalesce(v_session.grace_seconds, 5);
  v_expires_at := v_now + make_interval(secs => (v_duration + v_grace));
  v_override_deadline := v_now + interval '10 minutes';

  update public.attendance_sessions
  set
    started_at = v_now,
    expires_at = v_expires_at,
    override_deadline = v_override_deadline,
    status = 'active'
  where id = p_session_id;

  return jsonb_build_object(
    'success', true,
    'session_id', p_session_id,
    'session_code', v_session.session_code,
    'status', 'active',
    'started_at', v_now,
    'expires_at', v_expires_at,
    'duration_seconds', v_duration,
    'grace_seconds', v_grace,
    'override_deadline', v_override_deadline,
    'message', '30s attendance timer started!'
  );
end;
$$;

revoke all on function public.start_attendance_timer from public;
grant execute on function public.start_attendance_timer to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 3: join_attendance_session / mark_attendance_secure (Student)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.join_attendance_session(text);
drop function if exists public.join_attendance_session(text, double precision);
drop function if exists public.join_attendance_session(text, double precision, double precision);
drop function if exists public.join_attendance_session(text, double precision, double precision, double precision);

create or replace function public.join_attendance_session(
  p_session_code text,
  p_latitude double precision default null,
  p_longitude double precision default null,
  p_accuracy_meters double precision default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_now timestamptz := statement_timestamp();
  v_student_id uuid;
  v_student public.students;
  v_session public.attendance_sessions;
  v_subject public.subjects;
  v_distance_meters double precision;
  v_allowed_radius double precision;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  v_student_id := private.current_student_id();
  if v_student_id is null then
    raise exception 'authenticated user is not a student' using errcode = '42501';
  end if;

  select * into strict v_student
  from public.students
  where id = v_student_id;

  -- 1. Find the session matching the code for student's class and shift
  select * into v_session
  from public.attendance_sessions
  where upper(btrim(session_code)) = upper(btrim(p_session_code))
    and class_id = v_student.class_id
    and shift_id = v_student.shift_id
  order by created_at desc
  limit 1;

  if not found then
    return jsonb_build_object(
      'success', false,
      'code', 'SESSION_NOT_FOUND',
      'message', 'Session code not found for your class and shift.'
    );
  end if;

  -- 2. Check session status & timer window
  if v_session.status = 'created' then
    return jsonb_build_object(
      'success', false,
      'code', 'NOT_STARTED',
      'message', 'Session has not started yet. Please wait for CR to start the timer.'
    );
  end if;

  if v_session.status in ('closed', 'expired', 'cancelled', 'finalized') or v_now > v_session.expires_at then
    return jsonb_build_object(
      'success', false,
      'code', 'SESSION_EXPIRED',
      'message', 'The 30-second attendance window has expired. Please contact your CR.'
    );
  end if;

  -- 3. Check if student already marked attendance
  if exists (
    select 1 from public.attendance_records
    where session_id = v_session.id
      and student_id = v_student.id
  ) then
    return jsonb_build_object(
      'success', false,
      'code', 'ALREADY_MARKED',
      'message', 'You have already marked attendance for this session.'
    );
  end if;

  -- 4. Geofence & Location Validation (Haversine Distance)
  if v_session.latitude is not null and v_session.longitude is not null then
    if p_latitude is null or p_longitude is null then
      return jsonb_build_object(
        'success', false,
        'code', 'LOCATION_REQUIRED',
        'message', 'GPS location is required to verify classroom presence.'
      );
    end if;

    v_distance_meters := private.haversine_distance(
      v_session.latitude,
      v_session.longitude,
      p_latitude,
      p_longitude
    );

    v_allowed_radius := coalesce(v_session.radius_meters, 100.0);

    if v_distance_meters > v_allowed_radius then
      return jsonb_build_object(
        'success', false,
        'code', 'OUT_OF_RANGE',
        'distance_meters', round(v_distance_meters::numeric, 1),
        'allowed_radius', v_allowed_radius,
        'message', 'Location mismatch: You are ' || round(v_distance_meters)::text || 'm away from the classroom (limit is ' || round(v_allowed_radius)::text || 'm).'
      );
    end if;
  end if;

  -- 5. Record Attendance
  select * into v_subject
  from public.subjects
  where id = v_session.subject_id;

  insert into public.attendance_records (
    session_id,
    student_id,
    status,
    marked_at,
    client_timestamp,
    latitude,
    longitude,
    accuracy_meters,
    distance_meters
  ) values (
    v_session.id,
    v_student.id,
    'present',
    v_now,
    v_now,
    p_latitude,
    p_longitude,
    p_accuracy_meters,
    v_distance_meters
  );

  return jsonb_build_object(
    'success', true,
    'code', 'MARKED_PRESENT',
    'session_id', v_session.id,
    'subject_name', coalesce(v_subject.name, 'Subject'),
    'distance_meters', round(coalesce(v_distance_meters, 0)::numeric, 1),
    'marked_at', v_now,
    'message', 'Attendance marked successfully!'
  );
end;
$$;

revoke all on function public.join_attendance_session from public;
grant execute on function public.join_attendance_session to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 4: get_session_live_status (CR Real-Time Monitor)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.get_session_live_status(uuid);
create or replace function public.get_session_live_status(
  p_session_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_now timestamptz := statement_timestamp();
  v_session public.attendance_sessions;
  v_total_students int := 0;
  v_present_count int := 0;
  v_timer_seconds_left int := 0;
  v_override_seconds_left int := 0;
  v_attendees jsonb := '[]'::jsonb;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select * into v_session
  from public.attendance_sessions
  where id = p_session_id;

  if not found then
    return jsonb_build_object('success', false, 'message', 'Session not found');
  end if;

  -- Calculate remaining times
  if v_session.status = 'active' and v_session.expires_at > v_now then
    v_timer_seconds_left := greatest(0, extract(epoch from (v_session.expires_at - v_now))::int);
  else
    v_timer_seconds_left := 0;
  end if;

  if v_session.override_deadline is not null and v_session.override_deadline > v_now then
    v_override_seconds_left := greatest(0, extract(epoch from (v_session.override_deadline - v_now))::int);
  else
    v_override_seconds_left := 0;
  end if;

  -- Total students in class & shift
  select count(*)::int into v_total_students
  from public.students
  where class_id = v_session.class_id
    and shift_id = v_session.shift_id;

  -- Count present
  select count(*)::int into v_present_count
  from public.attendance_records
  where session_id = p_session_id
    and status in ('present', 'manual_override');

  -- List attendee details
  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'student_id', s.id,
        'roll_number', s.roll_number,
        'full_name', p.full_name,
        'status', ar.status,
        'marked_at', ar.marked_at,
        'distance_meters', round(ar.distance_meters::numeric, 1),
        'is_override', (ar.status = 'manual_override' or ar.corrected_by is not null)
      ) order by s.roll_number asc nulls last, p.full_name asc
    ),
    '[]'::jsonb
  ) into v_attendees
  from public.attendance_records ar
  join public.students s on s.id = ar.student_id
  join public.profiles p on p.id = s.profile_id
  where ar.session_id = p_session_id;

  return jsonb_build_object(
    'success', true,
    'session_id', v_session.id,
    'session_code', v_session.session_code,
    'status', v_session.status,
    'timer_seconds_left', v_timer_seconds_left,
    'override_seconds_left', v_override_seconds_left,
    'override_window_open', (v_override_seconds_left > 0),
    'total_students', v_total_students,
    'present_count', v_present_count,
    'attendees', v_attendees
  );
end;
$$;

revoke all on function public.get_session_live_status from public;
grant execute on function public.get_session_live_status to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 5: cr_manual_override_attendance (CR 10-Minute Window)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.cr_manual_override_attendance(uuid, uuid, text, text);
drop function if exists public.cr_manual_override_attendance(uuid, uuid, text);
drop function if exists public.cr_manual_override_attendance(uuid, uuid);
create or replace function public.cr_manual_override_attendance(
  p_session_id uuid,
  p_student_id uuid,
  p_status text default 'present',
  p_reason text default 'CR manual override'
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_now timestamptz := statement_timestamp();
  v_session public.attendance_sessions;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select * into v_session
  from public.attendance_sessions
  where id = p_session_id
  for update;

  if not found then
    return jsonb_build_object(
      'success', false,
      'code', 'SESSION_NOT_FOUND',
      'message', 'Attendance session not found.'
    );
  end if;

  -- Verify CR or Teacher authorization
  if v_session.created_by <> v_user_id and not exists (
    select 1 from public.profiles
    where id = v_user_id and role in ('teacher', 'admin')
  ) then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'You are not authorized to override attendance for this session.'
    );
  end if;

  -- Verify 10-Minute Override Window
  if v_session.override_deadline is null or v_now > v_session.override_deadline then
    return jsonb_build_object(
      'success', false,
      'code', 'OVERRIDE_EXPIRED',
      'message', 'The 10-minute manual override window has closed for this session.'
    );
  end if;

  -- Validate target student belongs to session's class and shift
  perform 1
  from public.students
  where id = p_student_id
    and class_id = v_session.class_id
    and shift_id = v_session.shift_id;

  if not found then
    return jsonb_build_object(
      'success', false,
      'code', 'STUDENT_NOT_FOUND',
      'message', 'Student does not belong to this session class/shift.'
    );
  end if;

  -- Upsert attendance record
  insert into public.attendance_records (
    session_id,
    student_id,
    status,
    marked_at,
    client_timestamp,
    corrected_by,
    corrected_at,
    override_reason
  ) values (
    p_session_id,
    p_student_id,
    p_status,
    v_now,
    v_now,
    v_user_id,
    v_now,
    p_reason
  )
  on conflict (session_id, student_id)
  do update set
    status = excluded.status,
    corrected_by = v_user_id,
    corrected_at = v_now,
    override_reason = excluded.override_reason;

  return jsonb_build_object(
    'success', true,
    'code', 'OVERRIDE_SAVED',
    'student_id', p_student_id,
    'status', p_status,
    'message', 'Student attendance status updated successfully.'
  );
end;
$$;

revoke all on function public.cr_manual_override_attendance from public;
grant execute on function public.cr_manual_override_attendance to authenticated;

-- ─────────────────────────────────────────────────────────────────────────────
-- RPC 6: get_session_student_roster (For CR Manual Override Roster UI)
-- ─────────────────────────────────────────────────────────────────────────────
drop function if exists public.get_session_student_roster(uuid);
create or replace function public.get_session_student_roster(
  p_session_id uuid
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_session public.attendance_sessions;
  v_roster jsonb;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select * into v_session
  from public.attendance_sessions
  where id = p_session_id;

  if not found then
    return jsonb_build_object('success', false, 'message', 'Session not found');
  end if;

  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'student_id', s.id,
        'roll_number', s.roll_number,
        'full_name', p.full_name,
        'enrollment_no', p.enrollment_number,
        'is_present', (ar.id is not null and ar.status in ('present', 'manual_override')),
        'marked_at', ar.marked_at,
        'distance_meters', round(ar.distance_meters::numeric, 1),
        'override_reason', ar.override_reason
      ) order by s.roll_number asc nulls last, p.full_name asc
    ),
    '[]'::jsonb
  ) into v_roster
  from public.students s
  join public.profiles p on p.id = s.profile_id
  left join public.attendance_records ar on ar.student_id = s.id and ar.session_id = p_session_id
  where s.class_id = v_session.class_id
    and s.shift_id = v_session.shift_id;

  return jsonb_build_object(
    'success', true,
    'session_id', v_session.id,
    'session_code', v_session.session_code,
    'roster', v_roster
  );
end;
$$;

revoke all on function public.get_session_student_roster from public;
grant execute on function public.get_session_student_roster to authenticated;