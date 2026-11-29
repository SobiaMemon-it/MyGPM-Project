-- Migration: 20260924140000_sync_student_to_ty_class.sql
-- Synchronize student records and subject offerings so all students have full subject coverage

do $$
declare
  v_class_id uuid;
  v_shift_fs_id uuid;
  v_sub_cc uuid;
  v_sub_mad uuid;
  v_sub_stqa uuid;
  v_sub_nis uuid;
  v_sub_proj uuid;
  v_sub_mooc uuid;
  v_student record;
  v_ses_id uuid;
  v_day date;
  v_ts timestamptz;
begin
  -- Find the IT TY Semester 5 Class
  select c.id into v_class_id
  from public.classes c
  join public.departments d on d.id = c.department_id
  where (d.code = 'IF' or d.name ilike '%Information Technology%')
    and c.semester = 5
  limit 1;

  if v_class_id is null then
    return;
  end if;

  select s.id into v_shift_fs_id
  from public.shifts s
  where s.class_id = v_class_id and s.name ilike '%First%'
  limit 1;

  -- Update all student records to this class and first shift
  update public.students
  set class_id = v_class_id,
      shift_id = coalesce(v_shift_fs_id, shift_id);

  -- Ensure subject offerings exist for all subjects in this class & shift
  select id into v_sub_cc from public.subjects where code = 'IT23110' limit 1;
  select id into v_sub_mad from public.subjects where code = 'CO23604' limit 1;
  select id into v_sub_stqa from public.subjects where code = 'IT23204' limit 1;
  select id into v_sub_nis from public.subjects where code = 'IT23109' limit 1;
  select id into v_sub_proj from public.subjects where code = 'IT23112' limit 1;
  select id into v_sub_mooc from public.subjects where code = 'IT23113' limit 1;

  for v_student in select * from public.students loop
    -- Ensure offerings
    insert into public.subject_offerings (subject_id, class_id, shift_id, is_active)
    values
      (v_sub_cc, v_student.class_id, v_student.shift_id, true),
      (v_sub_mad, v_student.class_id, v_student.shift_id, true),
      (v_sub_stqa, v_student.class_id, v_student.shift_id, true),
      (v_sub_nis, v_student.class_id, v_student.shift_id, true),
      (v_sub_proj, v_student.class_id, v_student.shift_id, true),
      (v_sub_mooc, v_student.class_id, v_student.shift_id, true)
    on conflict (subject_id, class_id, shift_id, group_id) do update set is_active = true;

    -- Ensure timetable entries for this student's class & shift
    if not exists (select 1 from public.timetable where class_id = v_student.class_id and shift_id = v_student.shift_id) then
      insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, entry_type, room)
      values
        (v_student.class_id, v_student.shift_id, v_sub_cc, 1, '08:00', '10:00', 'lecture', 'Room 210'),
        (v_student.class_id, v_student.shift_id, v_sub_mad, 1, '10:00', '11:00', 'lecture', 'Room 210'),
        (v_student.class_id, v_student.shift_id, v_sub_stqa, 1, '11:00', '13:00', 'lecture', 'Room 210'),
        (v_student.class_id, v_student.shift_id, v_sub_stqa, 1, '13:30', '15:30', 'practical', 'Lab 301');
    end if;

    -- Ensure active session for testing attendance marking
    delete from public.attendance_sessions where session_code = 'GPM101';
    insert into public.attendance_sessions (
      class_id, shift_id, subject_id, created_by, started_at, expires_at, status, session_code
    )
    values (
      v_student.class_id, v_student.shift_id, v_sub_mad, v_student.profile_id, now() - interval '10 minutes', now() + interval '2 hours', 'active', 'GPM101'
    );

    -- Create attendance records across past 14 days
    delete from public.attendance_records where student_id = v_student.id;
    for i in 1..14 loop
      v_day := (current_date - i);
      if extract(isodow from v_day) < 6 then
        v_ts := (v_day + time '09:05') at time zone 'Asia/Kolkata';
        insert into public.attendance_sessions (
          class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
        )
        values (
          v_student.class_id, v_student.shift_id, v_sub_cc, v_student.profile_id, (v_day + time '09:00') at time zone 'Asia/Kolkata', (v_day + time '10:00') at time zone 'Asia/Kolkata', (v_day + time '10:00') at time zone 'Asia/Kolkata', 'closed'
        )
        returning id into v_ses_id;

        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student.id, case when i in (3, 9) then 'absent' else 'present' end, v_ts, v_ts);

        v_ts := (v_day + time '10:04') at time zone 'Asia/Kolkata';
        insert into public.attendance_sessions (
          class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
        )
        values (
          v_student.class_id, v_student.shift_id, v_sub_mad, v_student.profile_id, (v_day + time '10:00') at time zone 'Asia/Kolkata', (v_day + time '11:00') at time zone 'Asia/Kolkata', (v_day + time '11:00') at time zone 'Asia/Kolkata', 'closed'
        )
        returning id into v_ses_id;

        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student.id, case when i in (5, 11) then 'absent' else 'present' end, v_ts, v_ts);

        v_ts := (v_day + time '11:03') at time zone 'Asia/Kolkata';
        insert into public.attendance_sessions (
          class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
        )
        values (
          v_student.class_id, v_student.shift_id, v_sub_stqa, v_student.profile_id, (v_day + time '11:00') at time zone 'Asia/Kolkata', (v_day + time '12:00') at time zone 'Asia/Kolkata', (v_day + time '12:00') at time zone 'Asia/Kolkata', 'closed'
        )
        returning id into v_ses_id;

        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student.id, case when i in (2, 8) then 'absent' else 'present' end, v_ts, v_ts);
      end if;
    end loop;
  end loop;

end $$;
