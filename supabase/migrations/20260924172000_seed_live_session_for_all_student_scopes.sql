-- Migration: 20260924172000_seed_live_session_for_all_student_scopes.sql
-- Ensure session 482915 exists for every student class and shift scope in the database

do $$
declare
  v_rec record;
  v_sub_id uuid;
  v_cr_id uuid;
begin
  -- Find an active subject
  select id into v_sub_id
  from public.subjects
  where name ilike '%Cloud Computing%' or code ilike '%CC%' or name ilike '%Mobile%'
  limit 1;

  if v_sub_id is null then
    select id into v_sub_id from public.subjects limit 1;
  end if;

  -- Find a profile to act as created_by
  select id into v_cr_id from public.profiles limit 1;

  -- This migration may run before any Auth/profile seed exists.
  if v_cr_id is null then
    return;
  end if;

  -- Remove any previous sessions with this code
  delete from public.attendance_sessions
  where session_code = '482915';

  -- Create active session for EVERY distinct (class_id, shift_id) present in students
  for v_rec in (select distinct class_id, shift_id from public.students) loop
    insert into public.attendance_sessions (
      subject_id,
      class_id,
      shift_id,
      created_by,
      started_at,
      expires_at,
      override_deadline,
      status,
      latitude,
      longitude,
      radius_meters,
      session_code,
      duration_seconds,
      grace_seconds
    ) values (
      v_sub_id,
      v_rec.class_id,
      v_rec.shift_id,
      v_cr_id,
      statement_timestamp(),
      statement_timestamp() + interval '2 hours',
      statement_timestamp() + interval '3 hours',
      'active',
      19.0601,
      72.8526,
      150000.0,
      '482915',
      30,
      5
    );
  end loop;

  -- Also create for all classes and shifts in system just in case
  for v_rec in (select id as shift_id, class_id from public.shifts) loop
    if not exists (
      select 1 from public.attendance_sessions
      where session_code = '482915'
        and class_id = v_rec.class_id
        and shift_id = v_rec.shift_id
    ) then
      insert into public.attendance_sessions (
        subject_id,
        class_id,
        shift_id,
        created_by,
        started_at,
        expires_at,
        override_deadline,
        status,
        latitude,
        longitude,
        radius_meters,
        session_code,
        duration_seconds,
        grace_seconds
      ) values (
        v_sub_id,
        v_rec.class_id,
        v_rec.shift_id,
        v_cr_id,
        statement_timestamp(),
        statement_timestamp() + interval '2 hours',
        statement_timestamp() + interval '3 hours',
        'active',
        19.0601,
        72.8526,
        150000.0,
        '482915',
        30,
        5
      );
    end if;
  end loop;

end;
$$;