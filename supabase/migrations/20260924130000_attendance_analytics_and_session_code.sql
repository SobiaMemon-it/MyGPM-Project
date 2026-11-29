-- Migration: 20260924130000_attendance_analytics_and_session_code.sql
-- Attendance analytics and session-code based attendance marking for students

-- 1. Add session_code to attendance_sessions
alter table public.attendance_sessions
  add column if not exists session_code text;

create index if not exists attendance_sessions_code_active_idx
  on public.attendance_sessions(session_code, status)
  where status = 'active';

-- 2. Secure RPC: get_student_attendance_analytics
create or replace function public.get_student_attendance_analytics()
returns jsonb
language plpgsql
security definer
set search_path = ''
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
     and ses.status in ('active', 'closed', 'expired')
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

revoke all on function public.get_student_attendance_analytics() from public;
grant execute on function public.get_student_attendance_analytics() to authenticated;

-- 3. Secure RPC: join_attendance_session
create or replace function public.join_attendance_session(
  p_session_code text,
  p_latitude double precision default null,
  p_longitude double precision default null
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
  v_record public.attendance_records;
  v_subject public.subjects;
  v_distance_meters double precision;
  v_haversine double precision;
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

  -- Look up active session matching code for this class & shift
  select * into v_session
  from public.attendance_sessions
  where upper(btrim(session_code)) = upper(btrim(p_session_code))
    and class_id = v_student.class_id
    and shift_id = v_student.shift_id
    and status = 'active'
    and expires_at > v_now
  for update;

  if not found then
    return jsonb_build_object(
      'success', false,
      'message', 'Invalid or expired session code.'
    );
  end if;

  -- Optional geofence validation
  if v_session.latitude is not null and v_session.longitude is not null and v_session.radius_meters is not null then
    if p_latitude is null or p_longitude is null then
      return jsonb_build_object(
        'success', false,
        'message', 'Location is required for this attendance session.'
      );
    end if;

    v_haversine := 2 * 6371000 * asin(
      sqrt(
        sin(radians(p_latitude - v_session.latitude) / 2) ^ 2 +
        cos(radians(v_session.latitude)) * cos(radians(p_latitude)) *
        sin(radians(p_longitude - v_session.longitude) / 2) ^ 2
      )
    );

    if v_haversine > v_session.radius_meters then
      return jsonb_build_object(
        'success', false,
        'message', 'You are outside the classroom boundary.'
      );
    end if;
  end if;

  -- Insert attendance record (idempotent)
  insert into public.attendance_records (
    session_id,
    student_id,
    status,
    marked_at,
    latitude,
    longitude,
    client_timestamp
  )
  values (
    v_session.id,
    v_student.id,
    'present',
    v_now,
    p_latitude,
    p_longitude,
    v_now
  )
  on conflict (session_id, student_id) do update
  set status = 'present'
  returning * into v_record;

  select * into v_subject
  from public.subjects
  where id = v_session.subject_id;

  return jsonb_build_object(
    'success', true,
    'message', 'Attendance marked successfully!',
    'subject_name', coalesce(v_subject.name, 'Subject'),
    'marked_at', to_char(v_record.marked_at at time zone 'Asia/Kolkata', 'YYYY-MM-DD HH12:MI AM')
  );
end;
$$;

revoke all on function public.join_attendance_session(text, double precision, double precision) from public;
grant execute on function public.join_attendance_session(text, double precision, double precision) to authenticated;
