-- Migration: 20260924160000_update_exact_tyss_timetable.sql
-- Exact TYSS Timetable (Monday - Saturday) as per official department schedule

do $$
declare
  v_class_id uuid;
  v_shift_id uuid;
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

  -- 2. Get Shift ID (Second Shift)
  select id into v_shift_id
  from public.shifts
  where class_id = v_class_id
  order by (case when name ilike '%Second%' then 1 else 2 end), created_at asc
  limit 1;

  if v_shift_id is null then
    insert into public.shifts (class_id, name, start_time, end_time)
    values (v_class_id, 'Second Shift', '08:00:00', '17:30:00')
    returning id into v_shift_id;
  end if;

  -- 3. Resolve Subject UUIDs (by code or name)
  select id into v_sub_cc from public.subjects where code in ('IT23110', '22516') or name ilike '%Cloud Computing%' limit 1;
  select id into v_sub_mad from public.subjects where code in ('CO23604', '22517') or name ilike '%Mobile Application%' limit 1;
  select id into v_sub_stqa from public.subjects where code in ('IT23204', '22518') or name ilike '%Software Testing%' limit 1;
  select id into v_sub_nis from public.subjects where code in ('IT23109', '22519') or name ilike '%Network and Information%' limit 1;
  select id into v_sub_mp from public.subjects where code in ('IT23112', '22520') or name ilike '%Major Project%' limit 1;
  select id into v_sub_mooc from public.subjects where code in ('IT23113', '22521') or name ilike '%MOOC%' limit 1;

  -- Fallbacks if null
  if v_sub_cc is null then select id into v_sub_cc from public.subjects limit 1; end if;
  if v_sub_mad is null then select id into v_sub_mad from public.subjects limit 1; end if;
  if v_sub_stqa is null then select id into v_sub_stqa from public.subjects limit 1; end if;
  if v_sub_nis is null then select id into v_sub_nis from public.subjects limit 1; end if;
  if v_sub_mp is null then select id into v_sub_mp from public.subjects limit 1; end if;
  if v_sub_mooc is null then select id into v_sub_mooc from public.subjects limit 1; end if;

  -- 4. Clear previous timetable entries for this class/shift to avoid stale slots
  delete from public.timetable
  where class_id = v_class_id;

  -- 5. Seed exact timetable entries

  -- MONDAY (Day 1)
  -- 10:00–12:00: PROJECT (NAW)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mp, 1, '10:00:00', '12:00:00', 'Project Lab', 'practical');
  -- 1:30–3:30: MOOC
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mooc, 1, '13:30:00', '15:30:00', 'Room 210', 'lecture');
  -- 3:30–5:30: MOOC
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mooc, 1, '15:30:00', '17:30:00', 'Room 210', 'lecture');

  -- TUESDAY (Day 2)
  -- 8:00–9:00: CC — V3 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 2, '08:00:00', '09:00:00', 'Room 210', 'lecture');
  -- 9:00–10:00: NIS — V4 / 301
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_nis, 2, '09:00:00', '10:00:00', 'Room 301', 'lecture');
  -- 10:00–12:00: MAD — PRACTICAL (CET LAB)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mad, 2, '10:00:00', '12:00:00', 'CET LAB', 'practical');
  -- 1:30–2:30: STQA — V6 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_stqa, 2, '13:30:00', '14:30:00', 'Room 210', 'lecture');
  -- 2:30–3:30: NIS — V4 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_nis, 2, '14:30:00', '15:30:00', 'Room 210', 'lecture');
  -- 3:30–4:30: STQA — PRACTICAL (CET LAB)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_stqa, 2, '15:30:00', '16:30:00', 'CET LAB', 'practical');

  -- WEDNESDAY (Day 3)
  -- 10:00–11:00: STQA — V6 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_stqa, 3, '10:00:00', '11:00:00', 'Room 210', 'lecture');
  -- 11:00–12:00: NIS — V4 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_nis, 3, '11:00:00', '12:00:00', 'Room 210', 'lecture');
  -- 1:30–2:30: MAD — V2 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mad, 3, '13:30:00', '14:30:00', 'Room 210', 'lecture');
  -- 2:30–3:30: MAD — V2 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mad, 3, '14:30:00', '15:30:00', 'Room 210', 'lecture');

  -- THURSDAY (Day 4)
  -- 10:00–12:00: PROJECT (NAW)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mp, 4, '10:00:00', '12:00:00', 'Room 210', 'practical');
  -- 12:00–1:00: NIS — V4 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_nis, 4, '12:00:00', '13:00:00', 'Room 210', 'lecture');
  -- 1:30–3:30: CC — PRACTICAL (Room 121)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 4, '13:30:00', '15:30:00', 'Room 121', 'practical');

  -- FRIDAY (Day 5)
  -- 8:00–9:00: CC — V3 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 5, '08:00:00', '09:00:00', 'Room 210', 'lecture');
  -- 9:00–10:00: CC — V3 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 5, '09:00:00', '10:00:00', 'Room 210', 'lecture');
  -- 10:00–12:00: MAD — PRACTICAL (CET LAB)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mad, 5, '10:00:00', '12:00:00', 'CET LAB', 'practical');
  -- 1:30–2:30: MAD — V2 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_mad, 5, '13:30:00', '14:30:00', 'Room 210', 'lecture');
  -- 2:30–3:30: STQA — V6 / 210
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_stqa, 5, '14:30:00', '15:30:00', 'Room 210', 'lecture');
  -- 3:30–5:30: STQA — PRACTICAL (CET LAB)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_stqa, 5, '15:30:00', '17:30:00', 'CET LAB', 'practical');

  -- SATURDAY (Day 6)
  -- 8:00–9:00: CC — PRACTICAL
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 6, '08:00:00', '09:00:00', 'Room 210', 'practical');
  -- 9:00–10:00: CC — PRACTICAL
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 6, '09:00:00', '10:00:00', 'Room 210', 'practical');
  -- 10:00–12:00: CC — PRACTICAL
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 6, '10:00:00', '12:00:00', 'Room 210', 'practical');
  -- 12:00–1:00: CC — PRACTICAL
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 6, '12:00:00', '13:00:00', 'Room 210', 'practical');
  -- 1:30–3:30: CC — PRACTICAL
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, room, entry_type)
  values (v_class_id, v_shift_id, v_sub_cc, 6, '13:30:00', '15:30:00', 'Room 210', 'practical');

end $$;
