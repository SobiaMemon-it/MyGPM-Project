-- Migration: 20260930120000_attendance_authorization_and_lifecycle.sql
-- Role-aware attendance authorization, session lifecycle, and status vocabulary.
--
-- Scope model (shared CR / teacher app):
--   cr      -> shift-scoped.   staff_assignments.subject_id IS NULL means
--                                "every subject in this class/shift".
--   teacher -> subject-scoped. staff_assignments.subject_id must be set.
--
-- Why this migration exists:
--   20260929190000_unified_staff_permissions.sql created staff_assignments with
--   subject_id NOT NULL and backfilled CR grants with
--   `where permission.subject_id is not null`, which silently dropped every
--   shift-wide cr_permissions row. The original cr_permissions table (subject_id
--   nullable) had modelled CR scope correctly; this migration restores it.
--
-- 20260929190000 also left the three production attendance RPCs
-- (create_attendance_session, get_session_live_status, get_session_student_roster)
-- with no authorization at all, gave any teacher/admin blanket override rights
-- on any session, and never transitioned sessions out of 'active'.

-- ---------------------------------------------------------------------------
-- 1. subject_id becomes nullable; NULL = shift-wide (CR only)
-- ---------------------------------------------------------------------------

alter table public.staff_assignments
  alter column subject_id drop not null;

-- The unique index is `unique nulls not distinct`, so NULL subject_id rows still
-- dedupe correctly and `on conflict (profile_id, subject_id, class_id, shift_id, group_id)`
-- keeps working.

-- ---------------------------------------------------------------------------
-- 2. Assignment scope validation
-- ---------------------------------------------------------------------------

create or replace function public.validate_staff_assignment_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_role text;
  v_profile_department_id uuid;
  v_subject_department_id uuid;
  v_class_department_id uuid;
begin
  select role, department_id
  into v_role, v_profile_department_id
  from public.profiles
  where id = new.profile_id;

  if v_role is null then
    raise exception 'staff assignment requires an existing profile'
      using errcode = '23514';
  end if;

  if v_role not in ('teacher', 'cr') then
    raise exception 'staff assignment requires a teacher or cr profile'
      using errcode = '23514';
  end if;

  -- Teachers are bound to a subject; a CR may be shift-wide (subject_id IS NULL)
  -- or narrowed to specific subjects.
  if v_role = 'teacher' and new.subject_id is null then
    raise exception 'teacher assignments are subject-scoped and require subject_id'
      using errcode = '23514';
  end if;

  select department_id into v_subject_department_id
  from public.subjects where id = new.subject_id;
  select department_id into v_class_department_id
  from public.classes where id = new.class_id;

  if v_profile_department_id is null
     or v_profile_department_id <> v_class_department_id then
    raise exception 'staff assignment must remain inside the profile department'
      using errcode = '23514';
  end if;

  -- Shift-wide rows have no subject, so there is nothing to check.
  if new.subject_id is not null
     and v_profile_department_id <> v_subject_department_id then
    raise exception 'staff assignment subject must match the profile department'
      using errcode = '23514';
  end if;

  -- shift_id/class_id pairing is already enforced by staff_assignments_shift_class_fkey.

  return new;
end;
$$;

revoke all on function public.validate_staff_assignment_scope() from public;

-- ---------------------------------------------------------------------------
-- 3. A NULL subject acts as a shift-wide wildcard
-- ---------------------------------------------------------------------------

create or replace function private.staff_has_any_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid
) returns boolean
language sql
stable
security definer
set search_path to ''
as $$
  select exists (
    select 1
    from public.staff_assignments assignment
    where assignment.profile_id = auth.uid()
      and (p_class_id is null or assignment.class_id = p_class_id)
      and (p_shift_id is null or assignment.shift_id = p_shift_id)
      and (
        assignment.subject_id is null
        or p_subject_id is null
        or assignment.subject_id = p_subject_id
      )
  );
$$;

create or replace function private.staff_has_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid,
  p_group_id uuid
) returns boolean
language sql
stable
security definer
set search_path to ''
as $$
  select exists (
    select 1
    from public.staff_assignments assignment
    where assignment.profile_id = auth.uid()
      and assignment.class_id = p_class_id
      and assignment.shift_id = p_shift_id
      and (
        assignment.subject_id is null
        or p_subject_id is null
        or assignment.subject_id = p_subject_id
      )
      and (
        (p_group_id is null and assignment.group_id is null)
        or (p_group_id is not null and (
          assignment.group_id is null or assignment.group_id = p_group_id
        ))
      )
  );
$$;

-- private.teacher_has_assignment and private.has_active_cr_permission are thin
-- aliases over the two functions above, so RLS on attendance_sessions and
-- attendance_records picks up the wildcard automatically.

-- ---------------------------------------------------------------------------
-- 4. Named gates for attendance authorization
-- ---------------------------------------------------------------------------

-- "May this staff member run attendance for exactly this scope?" Strict: the
-- class, shift, subject and group must all match an assignment. A NULL subject on
-- the caller's side is treated as "any subject", which is what a CR shift-wide
-- grant covers.
--
-- Note this deliberately does NOT treat NULL arguments as wildcards. Use
-- private.has_any_staff_scope() for the "may I run attendance anywhere?" probe;
-- otherwise can_run_attendance(null, null, null, null) can never match.
create or replace function private.can_run_attendance(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid,
  p_group_id uuid
) returns boolean
language sql
stable
security definer
set search_path to ''
as $$
  select private.is_admin()
    or (
      private.is_staff()
      and private.staff_has_assignment(
        p_class_id,
        p_shift_id,
        p_subject_id,
        p_group_id
      )
    );
$$;

-- "Does this account have any attendance scope at all?" Used to decide whether
-- to show staff the attendance entry points.
create or replace function private.has_any_staff_scope()
returns boolean
language sql
stable
security definer
set search_path to ''
as $$
  select private.is_admin()
    or (
      private.is_staff()
      and exists (
        select 1
        from public.staff_assignments assignment
        where assignment.profile_id = auth.uid()
      )
    );
$$;

grant execute on function private.can_run_attendance(uuid, uuid, uuid, uuid)
  to authenticated;

grant execute on function private.has_any_staff_scope()
  to authenticated;

-- ---------------------------------------------------------------------------
-- 5. Picker data for the shared CR / teacher app
-- ---------------------------------------------------------------------------

create or replace function public.get_my_staff_assignments()
returns jsonb
language plpgsql
stable
security definer
set search_path to ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_role text;
  v_scopes jsonb;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select role into v_role
  from public.profiles
  where id = v_user_id;

  if v_role is null or v_role not in ('teacher', 'cr', 'admin') then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'Only teachers and CRs have attendance scopes.'
    );
  end if;

  -- A shift-wide CR row (subject_id IS NULL) expands into every active subject
  -- offered in that class/shift. A teacher row already names its subject.
  -- Overlapping rows (a shift-wide grant plus a subject grant) are collapsed so
  -- the picker never lists the same subject twice.
  with mine as (
    select assignment.*
    from public.staff_assignments assignment
    where assignment.profile_id = v_user_id
  ),
  raw as (
    select
      mine.class_id,
      mine.shift_id,
      mine.group_id,
      coalesce(mine.subject_id, offering.subject_id) as subject_id,
      coalesce(mine.subject_id is null, false) as shift_wide,
      offering.id as offering_id,
      subject.is_practical
    from mine
    left join lateral (
      select
        offered.id,
        offered.subject_id
      from public.subject_offerings offered
      where mine.subject_id is null
        and offered.class_id = mine.class_id
        and offered.shift_id = mine.shift_id
        and offered.is_active
    ) offering on true
    join public.subjects subject on subject.id = coalesce(mine.subject_id, offering.subject_id)
  ),
  expanded as (
    select distinct on (class_id, shift_id, group_id, subject_id)
      class_id,
      shift_id,
      group_id,
      subject_id,
      shift_wide,
      offering_id,
      is_practical
    from raw
    order by
      class_id,
      shift_id,
      group_id,
      subject_id,
      shift_wide desc
  )
  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'class_id', expanded.class_id,
        'class_name', class.name,
        'semester', class.semester,
        'academic_year', class.academic_year,
        'shift_id', expanded.shift_id,
        'shift_name', shift.name,
        'group_id', expanded.group_id,
        'group_name', group_scope.name,
        'subject_id', expanded.subject_id,
        'subject_code', subject.code,
        'subject_name', subject.name,
        'is_practical', expanded.is_practical,
        'shift_wide', expanded.shift_wide,
        'offering_id', expanded.offering_id
      ) order by shift.name, subject.code
    ),
    '[]'::jsonb
  )
  into v_scopes
  from expanded
  join public.classes class on class.id = expanded.class_id
  join public.shifts shift on shift.id = expanded.shift_id
  join public.subjects subject on subject.id = expanded.subject_id
  left join public.practical_groups group_scope on group_scope.id = expanded.group_id;

  return jsonb_build_object(
    'success', true,
    'role', v_role,
    'is_shift_scoped', v_role = 'cr',
    'can_start_attendance', private.has_any_staff_scope(),
    'can_correct_attendance', private.has_any_staff_scope(),
    'scope_count', jsonb_array_length(v_scopes),
    'scopes', v_scopes
  );
end;
$$;

grant execute on function public.get_my_staff_assignments()
  to authenticated;

-- ---------------------------------------------------------------------------
-- 6. Attendance status vocabulary
--
-- The production override path (cr_manual_override_attendance) only emits
-- 'present' and 'absent'. 'late' is retained because the legacy correct_attendance
-- corrections flow uses it. What this constraint removes is the previously
-- unchecked status column, which let 'manual_override' (a value that is not a
-- status at all, but a flag already expressed by corrected_by) reach the table.
-- Presence is always counted as status = 'present', so 'late' never inflates it.
-- ---------------------------------------------------------------------------

alter table public.attendance_records
  drop constraint if exists attendance_records_status_not_blank;

alter table public.attendance_records
  drop constraint if exists attendance_records_status_check;

alter table public.attendance_records
  add constraint attendance_records_status_check
  check (status in ('present', 'absent', 'late'));

-- The legacy correction RPC accepted any non-blank string, so a typo surfaced as
-- a raw constraint violation. Reject unknown values up front instead.
create or replace function public.correct_attendance(
  p_record_id uuid,
  p_status text
)
returns public.attendance_records
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_profile_id uuid := auth.uid();
  v_record public.attendance_records;
  v_session public.attendance_sessions;
  v_status text := lower(btrim(coalesce(p_status, '')));
begin
  if v_profile_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if v_status = '' then
    raise exception 'attendance status is required' using errcode = '22023';
  end if;

  if v_status not in ('present', 'absent', 'late') then
    raise exception 'attendance status must be present, absent or late'
      using errcode = '22023';
  end if;

  select *
  into v_record
  from public.attendance_records
  where id = p_record_id
  for update;

  if not found then
    raise exception 'attendance record not found' using errcode = 'P0002';
  end if;

  select *
  into strict v_session
  from public.attendance_sessions
  where id = v_record.session_id;

  if not private.can_run_attendance(
    v_session.class_id,
    v_session.shift_id,
    v_session.subject_id,
    v_session.group_id
  ) then
    raise exception 'caller cannot correct attendance for this scope'
      using errcode = '42501';
  end if;

  update public.attendance_records
  set status = v_status,
      corrected_by = v_profile_id,
      corrected_at = statement_timestamp()
  where id = p_record_id
  returning * into v_record;

  return v_record;
end;
$$;

grant execute on function public.correct_attendance(uuid, text) to authenticated;

-- ---------------------------------------------------------------------------
-- 7. create_attendance_session -- require an attendance scope
-- ---------------------------------------------------------------------------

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

  -- CR: shift-scoped, so p_subject_id is any subject offered in the shift.
  -- teacher: subject-scoped, so the subject must match the assignment.
  if not private.can_run_attendance(
    p_class_id, p_shift_id, p_subject_id, p_group_id
  ) then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'You do not have an attendance scope for this class, shift and subject.'
    );
  end if;

  -- Validate location coordinates
  if p_latitude is null or p_longitude is null then
    return jsonb_build_object(
      'success', false,
      'code', 'LOCATION_REQUIRED',
      'message', 'GPS location is required to create a geofenced attendance session.'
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

grant execute on function public.create_attendance_session(
  uuid, uuid, uuid, double precision, double precision, double precision, uuid, uuid
) to authenticated;

-- ---------------------------------------------------------------------------
-- 8. start_attendance_timer -- scope-aware, not "any teacher on the platform"
-- ---------------------------------------------------------------------------

create or replace function public.start_attendance_timer(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path to ''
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

  if v_session.created_by <> v_user_id
     and not private.can_run_attendance(
       v_session.class_id,
       v_session.shift_id,
       v_session.subject_id,
       v_session.group_id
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

-- ---------------------------------------------------------------------------
-- 9. get_session_live_status -- gate, lazy finalize, present/absent vocabulary
-- ---------------------------------------------------------------------------

create or replace function public.get_session_live_status(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path to ''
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
    return jsonb_build_object('success', false, 'code', 'SESSION_NOT_FOUND',
      'message', 'Session not found');
  end if;

  if not private.can_run_attendance(
    v_session.class_id,
    v_session.shift_id,
    v_session.subject_id,
    v_session.group_id
  ) then
    return jsonb_build_object('success', false, 'code', 'UNAUTHORIZED',
      'message', 'You are not authorized to monitor this session.');
  end if;

  -- Lazy lifecycle: the app may never call finalize_attendance_session, so close
  -- the session here once the override window has elapsed. This keeps the student
  -- analytics denominator correct.
  if v_session.status = 'active'
     and v_session.override_deadline is not null
     and v_session.override_deadline <= v_now then
    update public.attendance_sessions
    set status = 'finalized',
        ended_at = coalesce(ended_at, v_now)
    where id = p_session_id and status = 'active';

    v_session.status := 'finalized';
    v_session.ended_at := coalesce(v_session.ended_at, v_now);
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

  -- Count present. 'absent' is a real recorded state, so only 'present' counts.
  select count(*)::int into v_present_count
  from public.attendance_records
  where session_id = p_session_id
    and status = 'present';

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
        'is_override', (ar.corrected_by is not null)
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

grant execute on function public.get_session_live_status(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- 10. get_session_student_roster -- gate + present/absent vocabulary
-- ---------------------------------------------------------------------------

create or replace function public.get_session_student_roster(p_session_id uuid)
returns jsonb
language plpgsql
security definer
set search_path to ''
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
    return jsonb_build_object('success', false, 'code', 'SESSION_NOT_FOUND',
      'message', 'Session not found');
  end if;

  if not private.can_run_attendance(
    v_session.class_id,
    v_session.shift_id,
    v_session.subject_id,
    v_session.group_id
  ) then
    return jsonb_build_object('success', false, 'code', 'UNAUTHORIZED',
      'message', 'You are not authorized to view this roster.');
  end if;

  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'student_id', s.id,
        'roll_number', s.roll_number,
        'full_name', p.full_name,
        'enrollment_no', p.enrollment_number,
        'is_present', (ar.id is not null and ar.status = 'present'),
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

grant execute on function public.get_session_student_roster(uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- 11. finalize_attendance_session -- explicit lifecycle endpoint
-- ---------------------------------------------------------------------------

create or replace function public.finalize_attendance_session(
  p_session_id uuid,
  p_target_status text default 'finalized'
)
returns jsonb
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_now timestamptz := statement_timestamp();
  v_session public.attendance_sessions;
  v_normalized text;
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if p_target_status not in ('finalized', 'cancelled') then
    return jsonb_build_object(
      'success', false,
      'code', 'INVALID_STATUS',
      'message', 'Target status must be finalized or cancelled.'
    );
  end if;

  v_normalized := p_target_status;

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

  if v_session.created_by <> v_user_id
     and not private.can_run_attendance(
       v_session.class_id,
       v_session.shift_id,
       v_session.subject_id,
       v_session.group_id
     ) then
    return jsonb_build_object(
      'success', false,
      'code', 'UNAUTHORIZED',
      'message', 'You are not authorized to close this session.'
    );
  end if;

  if v_normalized = 'finalized' then
    -- Only meaningful once the 10-minute correction window has closed.
    if v_session.status in ('finalized', 'cancelled') then
      return jsonb_build_object(
        'success', true,
        'code', 'ALREADY_CLOSED',
        'session_id', v_session.id,
        'status', v_session.status,
        'message', 'Session is already closed.'
      );
    end if;

    if v_session.override_deadline is null or v_now <= v_session.override_deadline then
      return jsonb_build_object(
        'success', false,
        'code', 'WINDOW_OPEN',
        'message', 'The 10-minute correction window is still open; corrections are still allowed.'
      );
    end if;
  else
    -- Cancelling is an operator abort, only valid before the window closes.
    if v_session.status <> 'created' and v_session.status <> 'active' then
      return jsonb_build_object(
        'success', false,
        'code', 'INVALID_STATUS',
        'message', 'Only a created or active session can be cancelled.'
      );
    end if;
  end if;

  update public.attendance_sessions
  set
    status = v_normalized,
    ended_at = coalesce(ended_at, v_now)
  where id = p_session_id;

  return jsonb_build_object(
    'success', true,
    'code', 'SESSION_CLOSED',
    'session_id', v_session.id,
    'status', v_normalized,
    'ended_at', v_now,
    'message', case
      when v_normalized = 'finalized' then 'Session finalized. Attendance is now locked.'
      else 'Session cancelled. No attendance was recorded.'
    end
  );
end;
$$;

grant execute on function public.finalize_attendance_session(uuid, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 12. cr_manual_override_attendance -- scope-aware + present/absent validation
-- ---------------------------------------------------------------------------

create or replace function public.cr_manual_override_attendance(
  p_session_id uuid,
  p_student_id uuid,
  p_status text default 'present',
  p_reason text default 'Manual override'
)
returns jsonb
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_now timestamptz := statement_timestamp();
  v_session public.attendance_sessions;
  v_status text := lower(btrim(coalesce(p_status, '')));
begin
  if v_user_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if v_status not in ('present', 'absent') then
    return jsonb_build_object(
      'success', false,
      'code', 'INVALID_STATUS',
      'message', 'Status must be present or absent.'
    );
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

  if v_session.created_by <> v_user_id
     and not private.can_run_attendance(
       v_session.class_id,
       v_session.shift_id,
       v_session.subject_id,
       v_session.group_id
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
    v_status,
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
    'status', v_status,
    'message', 'Student attendance status updated successfully.'
  );
end;
$$;

grant execute on function public.cr_manual_override_attendance(uuid, uuid, text, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 13. Student analytics must count finalized sessions
-- ---------------------------------------------------------------------------

create or replace function public.get_student_attendance_analytics()
returns jsonb
language plpgsql
security definer
set search_path to ''
as $$
declare
  v_student_id uuid;
  v_student public.students;
  v_result jsonb;
  v_total_classes int := 0;
  v_attended_classes int := 0;
  v_overall_pct int := 0;
  v_subject_list jsonb := '[]'::jsonb;
  v_history_list jsonb := '[]'::jsonb;
  v_date_records jsonb := '{}'::jsonb;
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

  -- Build Subject Attendance List & Date records
  with student_subjects as (
    select distinct s.id, s.name, s.code
    from public.subjects s
    join public.subject_offerings so on so.subject_id = s.id
    where so.class_id = v_student.class_id
      and so.shift_id = v_student.shift_id
      and so.is_active = true
  ),
  subject_stats as (
    select
      sub.id as subject_id,
      sub.name as subject_name,
      count(ses.id)::int as total_sessions,
      count(ar.id) filter (where ar.status = 'present')::int as attended_sessions
    from student_subjects sub
    left join public.attendance_sessions ses
      on ses.subject_id = sub.id
     and ses.class_id = v_student.class_id
     and ses.shift_id = v_student.shift_id
     and ses.status in ('active', 'closed', 'expired', 'finalized')
    left join public.attendance_records ar
      on ar.session_id = ses.id
     and ar.student_id = v_student.id
    group by sub.id, sub.name
  )
  select
    coalesce(sum(total_sessions), 0),
    coalesce(sum(attended_sessions), 0),
    coalesce(
      jsonb_agg(
        jsonb_build_object(
          'id', subject_id,
          'subject_name', subject_name,
          'attended', attended_sessions,
          'total_classes', case when total_sessions = 0 then 0 else total_sessions end,
          'percentage', case when total_sessions = 0 then 100 else round((attended_sessions::numeric / total_sessions::numeric) * 100)::int end
        )
      ),
      '[]'::jsonb
    )
  into v_total_classes, v_attended_classes, v_subject_list
  from subject_stats;

  if v_total_classes > 0 then
    v_overall_pct := round((v_attended_classes::numeric / v_total_classes::numeric) * 100)::int;
  else
    v_overall_pct := 100;
  end if;

  -- Build History List
  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'id', ar.id,
        'subject_name', s.name,
        'date', to_char(ses.started_at at time zone 'Asia/Kolkata', 'YYYY-MM-DD'),
        'time', to_char(ses.started_at at time zone 'Asia/Kolkata', 'HH12:MI AM'),
        'status', ar.status,
        'room', coalesce(tt.room, 'Classroom')
      ) order by ses.started_at desc
    ),
    '[]'::jsonb
  )
  into v_history_list
  from public.attendance_records ar
  join public.attendance_sessions ses on ses.id = ar.session_id
  join public.subjects s on s.id = ses.subject_id
  left join public.timetable tt on tt.id = ses.timetable_id
  where ar.student_id = v_student.id;

  -- Build Date records grouped by subject
  with subject_records as (
    select
      ses.subject_id,
      jsonb_agg(
        jsonb_build_object(
          'day', extract(day from ses.started_at at time zone 'Asia/Kolkata')::int,
          'month', extract(month from ses.started_at at time zone 'Asia/Kolkata')::int,
          'year', extract(year from ses.started_at at time zone 'Asia/Kolkata')::int,
          'status', upper(ar.status)
        )
      ) as records
    from public.attendance_records ar
    join public.attendance_sessions ses on ses.id = ar.session_id
    where ar.student_id = v_student.id
    group by ses.subject_id
  )
  select coalesce(
    jsonb_object_agg(subject_id::text, records),
    '{}'::jsonb
  )
  into v_date_records
  from subject_records;

  v_result := jsonb_build_object(
    'overall_percentage', v_overall_pct,
    'total_classes', v_total_classes,
    'attended_classes', v_attended_classes,
    'subject_attendance', v_subject_list,
    'history', v_history_list,
    'date_records', v_date_records
  );

  return v_result;
end;
$$;

grant execute on function public.get_student_attendance_analytics() to authenticated;

-- ---------------------------------------------------------------------------
-- 14. Seed the CR as shift-scoped (not one row per subject)
-- ---------------------------------------------------------------------------

do $$
declare
  v_profile_id uuid;
  v_class_id uuid;
  v_shift_id uuid;
begin
  -- SS24IF002 is seeded as a CR in 20260930000000_seed_official_student_roster.sql.
  -- A CR is scoped to a shift, so this is a single row with subject_id NULL.
  select student.profile_id, student.class_id, student.shift_id
  into v_profile_id, v_class_id, v_shift_id
  from public.students student
  join public.profiles profile on profile.id = student.profile_id
  where profile.enrollment_number = 'SS24IF002'
  limit 1;

  if v_profile_id is null then
    raise notice 'SS24IF002 not found; skipping CR shift-scope seed';
    return;
  end if;

  insert into public.staff_assignments (
    profile_id, subject_id, class_id, shift_id, group_id
  )
  values (v_profile_id, null, v_class_id, v_shift_id, null)
  on conflict (profile_id, subject_id, class_id, shift_id, group_id) do nothing;
end;
$$;
