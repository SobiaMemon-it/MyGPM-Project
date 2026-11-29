-- Migration: 20260924163000_distinct_fs_and_ss_timetables.sql
-- Explicit separation of First Shift (TYFS) and Second Shift (TYSS) Timetables

do $$
declare
  v_class_id uuid;
  v_shift_fs_id uuid;
  v_shift_ss_id uuid;
  v_sub_cc uuid;
  v_sub_mad uuid;
  v_sub_stqa uuid;
  v_sub_nis uuid;
  v_sub_mp uuid;
  v_sub_mooc uuid;
begin
  -- 1. Get class ID for Information Technology TY (Semester 5)
  select id into v_class_id
  from public.classes
  where department_id = (select id from public.departments where code = 'IF' limit 1)
    and semester = 5
  limit 1;

  if v_class_id is null then
    select id into v_class_id from public.classes limit 1;
  end if;

  -- 2. Ensure distinct First Shift and Second Shift rows exist in public.shifts
  select id into v_shift_fs_id
  from public.shifts
  where class_id = v_class_id and name ilike '%First%'
  limit 1;

  if v_shift_fs_id is null then
    insert into public.shifts (class_id, name)
    values (v_class_id, 'First Shift')
    returning id into v_shift_fs_id;
  end if;

  select id into v_shift_ss_id
  from public.shifts
  where class_id = v_class_id and name ilike '%Second%'
  limit 1;

  if v_shift_ss_id is null then
    insert into public.shifts (class_id, name)
    values (v_class_id, 'Second Shift')
    returning id into v_shift_ss_id;
  end if;

  -- 3. Resolve Subject UUIDs
  select id into v_sub_cc from public.subjects where code in ('IT23110', '22516') or name ilike '%Cloud Computing%' limit 1;
  select id into v_sub_mad from public.subjects where code in ('CO23604', '22517') or name ilike '%Mobile Application%' limit 1;
  select id into v_sub_stqa from public.subjects where code in ('IT23204', '22518') or name ilike '%Software Testing%' limit 1;
  select id into v_sub_nis from public.subjects where code in ('IT23109', '22519') or name ilike '%Network and Information%' limit 1;
  select id into v_sub_mp from public.subjects where code in ('IT23112', '22520') or name ilike '%Major Project%' limit 1;
  select id into v_sub_mooc from public.subjects where code in ('IT23113', '22521') or name ilike '%MOOC%' limit 1;

  -- 4. Ensure subject offerings for BOTH shifts
  insert into public.subject_offerings (subject_id, class_id, shift_id, is_active)
  values
    (v_sub_cc, v_class_id, v_shift_fs_id, true),
    (v_sub_mad, v_class_id, v_shift_fs_id, true),
    (v_sub_stqa, v_class_id, v_shift_fs_id, true),
    (v_sub_nis, v_class_id, v_shift_fs_id, true),
    (v_sub_mp, v_class_id, v_shift_fs_id, true),
    (v_sub_mooc, v_class_id, v_shift_fs_id, true),
    (v_sub_cc, v_class_id, v_shift_ss_id, true),
    (v_sub_mad, v_class_id, v_shift_ss_id, true),
    (v_sub_stqa, v_class_id, v_shift_ss_id, true),
    (v_sub_nis, v_class_id, v_shift_ss_id, true),
    (v_sub_mp, v_class_id, v_shift_ss_id, true),
    (v_sub_mooc, v_class_id, v_shift_ss_id, true)
  on conflict (subject_id, class_id, shift_id, group_id) do nothing;

  -- 5. Delete existing timetable rows for these shifts before reseeding
  delete from public.timetable
  where class_id = v_class_id and (shift_id = v_shift_fs_id or shift_id = v_shift_ss_id);

  -- =========================================================================
  -- FIRST SHIFT (TYFS) TIMETABLE
  -- =========================================================================
  -- Monday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_fs_id, v_sub_cc, 1, '07:30:00', '09:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 1, '09:30:00', '10:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 1, '10:30:00', '11:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 1, '12:00:00', '14:00:00', 'Lab 1', 'practical');

  -- Tuesday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_fs_id, v_sub_nis, 2, '07:30:00', '09:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_cc, 2, '09:30:00', '10:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 2, '10:30:00', '11:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 2, '12:00:00', '14:00:00', 'Lab 2', 'practical');

  -- Wednesday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_fs_id, v_sub_stqa, 3, '07:30:00', '09:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 3, '09:30:00', '10:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_cc, 3, '10:30:00', '11:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_cc, 3, '12:00:00', '14:00:00', 'Lab 3', 'practical');

  -- Thursday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_fs_id, v_sub_mp, 4, '07:30:00', '09:30:00', 'Room 404', 'practical'),
    (v_class_id, v_shift_fs_id, v_sub_mooc, 4, '09:30:00', '11:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 4, '12:00:00', '14:00:00', 'Lab 4', 'practical');

  -- Friday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_fs_id, v_sub_mp, 5, '07:30:00', '09:30:00', 'Room 404', 'practical'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 5, '09:30:00', '10:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 5, '10:30:00', '11:30:00', 'Room 401', 'lecture'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 5, '12:00:00', '14:00:00', 'Lab 1', 'practical');

  -- =========================================================================
  -- SECOND SHIFT (TYSS) TIMETABLE (EXACT USER SPECIFIED)
  -- =========================================================================
  -- Monday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_mp, 1, '10:00:00', '12:00:00', 'Project Lab', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_mooc, 1, '13:30:00', '15:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_mooc, 1, '15:30:00', '17:30:00', 'Room 210', 'lecture');

  -- Tuesday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_cc, 2, '08:00:00', '09:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_nis, 2, '09:00:00', '10:00:00', 'Room 301', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_mad, 2, '10:00:00', '12:00:00', 'CET LAB', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_stqa, 2, '13:30:00', '14:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_nis, 2, '14:30:00', '15:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_stqa, 2, '15:30:00', '16:30:00', 'CET LAB', 'practical');

  -- Wednesday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_stqa, 3, '10:00:00', '11:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_nis, 3, '11:00:00', '12:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_mad, 3, '13:30:00', '14:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_mad, 3, '14:30:00', '15:30:00', 'Room 210', 'lecture');

  -- Thursday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_mp, 4, '10:00:00', '12:00:00', 'Room 210', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_nis, 4, '12:00:00', '13:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 4, '13:30:00', '15:30:00', 'Room 121', 'practical');

  -- Friday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_cc, 5, '08:00:00', '09:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 5, '09:00:00', '10:00:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_mad, 5, '10:00:00', '12:00:00', 'CET LAB', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_mad, 5, '13:30:00', '14:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_stqa, 5, '14:30:00', '15:30:00', 'Room 210', 'lecture'),
    (v_class_id, v_shift_ss_id, v_sub_stqa, 5, '15:30:00', '17:30:00', 'CET LAB', 'practical');

  -- Saturday
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type) values
    (v_class_id, v_shift_ss_id, v_sub_cc, 6, '08:00:00', '09:00:00', 'Room 210', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 6, '09:00:00', '10:00:00', 'Room 210', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 6, '10:00:00', '12:00:00', 'Room 210', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 6, '12:00:00', '13:00:00', 'Room 210', 'practical'),
    (v_class_id, v_shift_ss_id, v_sub_cc, 6, '13:30:00', '15:30:00', 'Room 210', 'practical');

  -- 6. Ensure student Aman Agarwal is mapped to Second Shift (TYSS)
  update public.students
  set class_id = v_class_id,
      shift_id = v_shift_ss_id
  where profile_id in (
    select id from auth.users where email = 'amanagarwal.202020@gmail.com'
  );

end $$;
