-- Migration: 20260924133000_seed_attendance_sample_data.sql
-- Seed sample attendance sessions & records for IT TY Semester 5

do $$
declare
  v_student_id uuid;
  v_class_id uuid;
  v_shift_id uuid;
  v_sub_cc uuid;
  v_sub_mad uuid;
  v_sub_stqa uuid;
  v_sub_nis uuid;
  v_profile_id uuid;
  v_ses_id uuid;
  v_day date;
  v_ts timestamptz;
begin
  select s.id, s.class_id, s.shift_id, s.profile_id
  into v_student_id, v_class_id, v_shift_id, v_profile_id
  from public.students s
  limit 1;

  if v_student_id is null then
    return;
  end if;

  select id into v_sub_cc from public.subjects where code = 'IT23110' limit 1;
  select id into v_sub_mad from public.subjects where code = 'CO23604' limit 1;
  select id into v_sub_stqa from public.subjects where code = 'IT23204' limit 1;
  select id into v_sub_nis from public.subjects where code = 'IT23109' limit 1;

  -- Create active session for today with session_code 'GPM101'
  if not exists (select 1 from public.attendance_sessions where session_code = 'GPM101' and status = 'active') then
    insert into public.attendance_sessions (
      class_id, shift_id, subject_id, created_by, started_at, expires_at, status, session_code
    )
    values (
      v_class_id, v_shift_id, v_sub_mad, v_profile_id, now() - interval '10 minutes', now() + interval '50 minutes', 'active', 'GPM101'
    );
  end if;

  -- Create historical sessions across past 14 days
  for i in 1..14 loop
    v_day := (current_date - i);
    -- Skip weekends
    if extract(isodow from v_day) < 6 then
      -- CC Session
      v_ts := (v_day + time '09:05') at time zone 'Asia/Kolkata';
      insert into public.attendance_sessions (
        class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
      )
      values (
        v_class_id, v_shift_id, v_sub_cc, v_profile_id, (v_day + time '09:00') at time zone 'Asia/Kolkata', (v_day + time '10:00') at time zone 'Asia/Kolkata', (v_day + time '10:00') at time zone 'Asia/Kolkata', 'closed'
      )
      returning id into v_ses_id;

      -- Mark Present for most, absent for some
      if i not in (3, 9) then
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'present', v_ts, v_ts)
        on conflict do nothing;
      else
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'absent', v_ts, v_ts)
        on conflict do nothing;
      end if;

      -- MAD Session
      v_ts := (v_day + time '10:04') at time zone 'Asia/Kolkata';
      insert into public.attendance_sessions (
        class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
      )
      values (
        v_class_id, v_shift_id, v_sub_mad, v_profile_id, (v_day + time '10:00') at time zone 'Asia/Kolkata', (v_day + time '11:00') at time zone 'Asia/Kolkata', (v_day + time '11:00') at time zone 'Asia/Kolkata', 'closed'
      )
      returning id into v_ses_id;

      if i not in (5, 11) then
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'present', v_ts, v_ts)
        on conflict do nothing;
      else
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'absent', v_ts, v_ts)
        on conflict do nothing;
      end if;

      -- STQA Session
      v_ts := (v_day + time '11:03') at time zone 'Asia/Kolkata';
      insert into public.attendance_sessions (
        class_id, shift_id, subject_id, created_by, started_at, expires_at, ended_at, status
      )
      values (
        v_class_id, v_shift_id, v_sub_stqa, v_profile_id, (v_day + time '11:00') at time zone 'Asia/Kolkata', (v_day + time '12:00') at time zone 'Asia/Kolkata', (v_day + time '12:00') at time zone 'Asia/Kolkata', 'closed'
      )
      returning id into v_ses_id;

      if i not in (2, 8) then
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'present', v_ts, v_ts)
        on conflict do nothing;
      else
        insert into public.attendance_records (session_id, student_id, status, marked_at, client_timestamp)
        values (v_ses_id, v_student_id, 'absent', v_ts, v_ts)
        on conflict do nothing;
      end if;

    end if;
  end loop;

end $$;
