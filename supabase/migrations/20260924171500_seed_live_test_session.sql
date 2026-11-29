-- Migration: 20260924171500_seed_live_test_session.sql
-- Seed an active attendance session for testing on real device

do $$
declare
  v_class_id uuid;
  v_shift_ss_id uuid;
  v_shift_fs_id uuid;
  v_sub_cc_id uuid;
  v_cr_profile_id uuid;
  v_session_id uuid;
begin
  -- Find IT TY class
  select id into v_class_id
  from public.classes
  where semester = 5 and name ilike '%Information Technology%'
  limit 1;

  if v_class_id is null then
    select id into v_class_id from public.classes limit 1;
  end if;

  -- Find Second Shift and First Shift
  select id into v_shift_ss_id
  from public.shifts
  where class_id = v_class_id and name ilike '%Second%'
  limit 1;

  select id into v_shift_fs_id
  from public.shifts
  where class_id = v_class_id and name ilike '%First%'
  limit 1;

  -- Find Cloud Computing subject
  select id into v_sub_cc_id
  from public.subjects
  where name ilike '%Cloud Computing%' or code ilike '%CC%' or name ilike '%Mobile%'
  limit 1;

  -- Find any profile for created_by
  select id into v_cr_profile_id
  from public.profiles
  limit 1;

  -- This migration may run before any Auth/profile seed exists. In that case,
  -- leave attendance seeding to the later all-scopes migration.
  if v_cr_profile_id is null then
    return;
  end if;

  -- Clean up previous test sessions with code 482915
  delete from public.attendance_sessions
  where session_code = '482915';

  -- Create active session for Second Shift (Aman's shift)
  if v_shift_ss_id is not null and v_sub_cc_id is not null then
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
      v_sub_cc_id,
      v_class_id,
      v_shift_ss_id,
      v_cr_profile_id,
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
    ) returning id into v_session_id;
  end if;

  -- Also create active session for First Shift just in case
  if v_shift_fs_id is not null and v_sub_cc_id is not null then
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
      v_sub_cc_id,
      v_class_id,
      v_shift_fs_id,
      v_cr_profile_id,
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

end;
$$;