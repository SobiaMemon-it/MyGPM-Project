-- Migration: 20260924153000_seed_full_weekly_timetable.sql
-- Complete Monday-Friday timetable for TYFS & TYSS

do $$
declare
  v_class_id uuid;
  v_shift_fs_id uuid;
  v_shift_ss_id uuid;
  v_sub_cc uuid;
  v_sub_mad uuid;
  v_sub_stqa uuid;
  v_sub_nis uuid;
  v_sub_proj uuid;
  v_sub_mooc uuid;
begin
  select c.id into v_class_id
  from public.classes c
  join public.departments d on d.id = c.department_id
  where (d.code = 'IF' or d.name ilike '%Information Technology%')
    and c.semester = 5
  limit 1;

  if v_class_id is null then
    return;
  end if;

  select s.id into v_shift_fs_id from public.shifts s where s.class_id = v_class_id and s.name ilike '%First%' limit 1;
  if v_shift_fs_id is null then
    select s.id into v_shift_fs_id from public.shifts s where s.class_id = v_class_id limit 1;
  end if;
  if v_shift_fs_id is null then
    insert into public.shifts (class_id, name) values (v_class_id, 'First Shift') returning id into v_shift_fs_id;
  end if;

  select s.id into v_shift_ss_id from public.shifts s where s.class_id = v_class_id and s.name ilike '%Second%' limit 1;

  select id into v_sub_cc from public.subjects where code = 'IT23110' limit 1;
  select id into v_sub_mad from public.subjects where code = 'CO23604' limit 1;
  select id into v_sub_stqa from public.subjects where code = 'IT23204' limit 1;
  select id into v_sub_nis from public.subjects where code = 'IT23109' limit 1;
  select id into v_sub_proj from public.subjects where code = 'IT23112' limit 1;
  select id into v_sub_mooc from public.subjects where code = 'IT23113' limit 1;

  delete from public.timetable where class_id = v_class_id;

  -- First Shift (TYFS) Mon - Fri
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, entry_type, room)
  values
    -- Monday (1)
    (v_class_id, v_shift_fs_id, v_sub_cc, 1, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 1, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 1, '11:00', '13:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 1, '13:30', '15:30', 'practical', 'Lab 301'),
    -- Tuesday (2)
    (v_class_id, v_shift_fs_id, v_sub_cc, 2, '09:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 2, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 2, '11:00', '13:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 2, '13:30', '15:30', 'practical', 'Lab 301'),
    -- Wednesday (3)
    (v_class_id, v_shift_fs_id, v_sub_mad, 3, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 3, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 3, '11:00', '13:00', 'practical', 'CET Lab'),
    (v_class_id, v_shift_fs_id, v_sub_proj, 3, '13:30', '15:30', 'practical', 'Project Lab'),
    -- Thursday (4)
    (v_class_id, v_shift_fs_id, v_sub_nis, 4, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_cc, 4, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_cc, 4, '11:00', '13:00', 'practical', 'Lab 301'),
    (v_class_id, v_shift_fs_id, v_sub_mooc, 4, '13:30', '15:30', 'lecture', 'Room 210'),
    -- Friday (5)
    (v_class_id, v_shift_fs_id, v_sub_cc, 5, '08:00', '09:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad, 5, '09:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa, 5, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis, 5, '11:00', '12:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_proj, 5, '12:00', '14:00', 'practical', 'Project Lab');

  if v_shift_ss_id is not null then
    -- Second Shift (TYSS) Mon - Fri
    insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, entry_type, room)
    values
      -- Monday (1)
      (v_class_id, v_shift_ss_id, v_sub_proj, 1, '11:00', '13:00', 'practical', 'Project Lab'),
      (v_class_id, v_shift_ss_id, v_sub_mooc, 1, '13:30', '17:30', 'lecture', 'Room 210'),
      -- Tuesday (2)
      (v_class_id, v_shift_ss_id, v_sub_cc, 2, '08:00', '10:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_nis, 2, '10:00', '12:00', 'practical', 'Lab 301'),
      (v_class_id, v_shift_ss_id, v_sub_mad, 2, '12:00', '13:00', 'practical', 'CET Lab'),
      (v_class_id, v_shift_ss_id, v_sub_stqa, 2, '13:30', '14:30', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_stqa, 2, '14:30', '16:30', 'practical', 'CET Lab'),
      -- Wednesday (3)
      (v_class_id, v_shift_ss_id, v_sub_stqa, 3, '10:00', '11:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_cc, 3, '11:00', '13:00', 'practical', 'Lab 301'),
      (v_class_id, v_shift_ss_id, v_sub_mad, 3, '13:30', '15:30', 'lecture', 'Room 210'),
      -- Thursday (4)
      (v_class_id, v_shift_ss_id, v_sub_mad, 4, '08:00', '10:00', 'practical', 'CET Lab'),
      (v_class_id, v_shift_ss_id, v_sub_nis, 4, '10:00', '12:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_cc, 4, '12:00', '13:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_proj, 4, '13:30', '15:30', 'practical', 'Project Lab'),
      -- Friday (5)
      (v_class_id, v_shift_ss_id, v_sub_stqa, 5, '08:00', '09:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_nis, 5, '09:00', '10:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_cc, 5, '10:00', '11:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_mad, 5, '11:00', '12:00', 'lecture', 'Room 210'),
      (v_class_id, v_shift_ss_id, v_sub_proj, 5, '12:00', '14:00', 'practical', 'Project Lab');
  end if;

end $$;
