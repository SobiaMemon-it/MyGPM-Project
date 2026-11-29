begin;

-- ---------------------------------------------------------------------------
-- 1. attendance_sessions records the accuracy of the fix that anchors the
--    geofence centre. Without it the CR's own uncertainty is discarded and the
--    radius is compared against a point we do not actually know to +-100m.
-- ---------------------------------------------------------------------------

alter table public.attendance_sessions
  add column if not exists accuracy_meters double precision;

alter table public.attendance_sessions
  drop constraint if exists attendance_sessions_accuracy_check;

alter table public.attendance_sessions
  add constraint attendance_sessions_accuracy_check
  check (accuracy_meters is null or accuracy_meters >= 0);

-- ---------------------------------------------------------------------------
-- 2. create_attendance_session -- accept and store the CR fix accuracy
-- ---------------------------------------------------------------------------

drop function if exists public.create_attendance_session(
  uuid, uuid, uuid, double precision, double precision, double precision, uuid, uuid
);

create or replace function public.create_attendance_session(
  p_subject_id uuid,
  p_class_id uuid,
  p_shift_id uuid,
  p_latitude double precision,
  p_longitude double precision,
  p_radius_meters double precision default 100.0,
  p_group_id uuid default null,
  p_timetable_id uuid default null,
  p_accuracy_meters double precision default null
)
returns jsonb
language plpgsql
security definer
set search_path to ''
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

  if not private.can_run_attendance(
    p_class_id, p_shift_id, p_subject_id, p_group_id
  ) then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'You do not have an attendance scope for this class, shift and subject.'
    );
  end if;

  if p_latitude is null or p_longitude is null then
    return jsonb_build_object(
      'success', false,
      'code', 'LOCATION_REQUIRED',
      'message', 'GPS location is required to create a geofenced attendance session.'
    );
  end if;

  if p_accuracy_meters is not null and p_accuracy_meters > 50.0 then
    return jsonb_build_object(
      'success', false,
      'code', 'LOCATION_ACCURACY_TOO_LOW',
      'accuracy_meters', round(p_accuracy_meters::numeric, 1),
      'allowed_accuracy', 50.0,
      'message', 'Your GPS fix is only ' || round(p_accuracy_meters)::text ||
        'm accurate. We need 50m or better - move near a window or into the open and try again.'
    );
  end if;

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
    accuracy_meters,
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
    statement_timestamp() + interval '1 hour',
    'created',
    p_latitude,
    p_longitude,
    coalesce(p_radius_meters, 100.0),
    p_accuracy_meters,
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
    'accuracy_meters', p_accuracy_meters,
    'message', 'Session created. Announce the code to students and tap Start Timer.'
  );
end;
$$;

grant execute on function public.create_attendance_session(
  uuid, uuid, uuid, double precision, double precision, double precision, uuid, uuid, double precision
) to authenticated;

-- ---------------------------------------------------------------------------
-- 3. join_attendance_session -- the allowed radius now carries both fixes'
--    uncertainty. Two devices reporting +-50m can legitimately read ~110m
--    apart while standing next to each other, so a flat radius rejects honest
--    students. Inflating by sqrt(a_cr^2 + a_student^2) is the correct
--    combination of two independent error circles. A claim above 50m is
--    rejected so a tampered client cannot buy itself an unlimited radius.
-- ---------------------------------------------------------------------------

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

  if v_session.latitude is not null and v_session.longitude is not null then
    if p_latitude is null or p_longitude is null then
      return jsonb_build_object(
        'success', false,
        'code', 'LOCATION_REQUIRED',
        'message', 'GPS location is required to verify classroom presence.'
      );
    end if;

    if p_accuracy_meters is not null and p_accuracy_meters > 50.0 then
      return jsonb_build_object(
        'success', false,
        'code', 'LOCATION_ACCURACY_TOO_LOW',
        'accuracy_meters', round(p_accuracy_meters::numeric, 1),
        'allowed_accuracy', 50.0,
        'message', 'Your GPS fix is only ' || round(p_accuracy_meters)::text ||
          'm accurate. We need 50m or better - move near a window or into the open and try again.'
      );
    end if;

    v_distance_meters := private.haversine_distance(
      v_session.latitude,
      v_session.longitude,
      p_latitude,
      p_longitude
    );

    v_allowed_radius := coalesce(v_session.radius_meters, 100.0)
      + sqrt(
          power(coalesce(v_session.accuracy_meters, 0.0), 2)
          + power(coalesce(p_accuracy_meters, 0.0), 2)
        );

    if v_distance_meters > v_allowed_radius then
      return jsonb_build_object(
        'success', false,
        'code', 'OUT_OF_RANGE',
        'distance_meters', round(v_distance_meters::numeric, 1),
        'allowed_radius', round(v_allowed_radius::numeric, 1),
        'message', 'Location mismatch: You are ' || round(v_distance_meters)::text ||
          'm away from the classroom (limit is ' || round(v_allowed_radius)::text || 'm).'
      );
    end if;
  end if;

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
    'allowed_radius', round(v_allowed_radius::numeric, 1),
    'marked_at', v_now,
    'message', 'Attendance marked successfully!'
  );
end;
$$;

commit;
