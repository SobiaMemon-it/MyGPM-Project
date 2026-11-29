begin;

create temporary table security_test_results (
  test_name text primary key,
  passed boolean not null,
  detail text not null
) on commit drop;

create function pg_temp.expect_error(
  p_test_name text,
  p_statement text,
  p_expected_sqlstate text
)
returns void
language plpgsql
as $$
begin
  execute p_statement;
  insert into pg_temp.security_test_results
  values (p_test_name, false, 'statement unexpectedly succeeded');
exception
  when others then
    insert into pg_temp.security_test_results
    values (
      p_test_name,
      sqlstate = p_expected_sqlstate,
      sqlstate || ': ' || sqlerrm
    );
end;
$$;

create function pg_temp.expect_success(p_test_name text, p_statement text)
returns void
language plpgsql
as $$
begin
  execute p_statement;
  insert into pg_temp.security_test_results values (p_test_name, true, 'succeeded');
exception
  when others then
    insert into pg_temp.security_test_results
    values (p_test_name, false, sqlstate || ': ' || sqlerrm);
end;
$$;

create function pg_temp.expect_count(
  p_test_name text,
  p_query text,
  p_expected bigint
)
returns void
language plpgsql
as $$
declare
  v_actual bigint;
begin
  execute p_query into v_actual;
  insert into pg_temp.security_test_results
  values (
    p_test_name,
    v_actual = p_expected,
    format('expected %s, got %s', p_expected, v_actual)
  );
exception
  when others then
    insert into pg_temp.security_test_results
    values (p_test_name, false, sqlstate || ': ' || sqlerrm);
end;
$$;

create function pg_temp.set_authenticated_user(p_user_id uuid)
returns void
language plpgsql
as $$
begin
  perform set_config('request.jwt.claim.role', 'authenticated', true);
  perform set_config('request.jwt.claim.sub', p_user_id::text, true);
end;
$$;

create function pg_temp.expect_value(
  p_test_name text,
  p_query text,
  p_expected text
)
returns void
language plpgsql
as $$
declare
  v_actual text;
begin
  execute p_query into v_actual;
  insert into pg_temp.security_test_results
  values (
    p_test_name,
    v_actual is not distinct from p_expected,
    format('expected %s, got %s', p_expected, coalesce(v_actual, '<null>'))
  );
exception
  when others then
    insert into pg_temp.security_test_results
    values (p_test_name, false, sqlstate || ': ' || sqlerrm);
end;
$$;

do $grants$
declare
  v_temp_schema text := pg_my_temp_schema()::regnamespace::text;
begin
  execute format(
    'grant select, insert on table %I.security_test_results to anon, authenticated',
    v_temp_schema
  );
  execute format(
    'grant execute on function %I.expect_error(text, text, text) to anon, authenticated',
    v_temp_schema
  );
  execute format(
    'grant execute on function %I.expect_success(text, text) to anon, authenticated',
    v_temp_schema
  );
  execute format(
    'grant execute on function %I.expect_count(text, text, bigint) to anon, authenticated',
    v_temp_schema
  );
  execute format(
    'grant execute on function %I.expect_value(text, text, text) to anon, authenticated',
    v_temp_schema
  );
end;
$grants$;

insert into auth.users (id, email, raw_user_meta_data) values (
  '00000000-0000-0000-0000-00000000000d',
  'self-signup@example.test',
  '{"enrollment_number":"ZZ99IF999"}'::jsonb
);

select pg_temp.expect_value(
  'student_signup_creates_fixed_student_role',
  $sql$select role from public.profiles
    where id = '00000000-0000-0000-0000-00000000000d'$sql$,
  'student'
);
select pg_temp.expect_value(
  'student_signup_stores_normalized_enrollment',
  $sql$select enrollment_number from public.profiles
    where id = '00000000-0000-0000-0000-00000000000d'$sql$,
  'ZZ99IF999'
);
select pg_temp.expect_count(
  'student_signup_does_not_invent_student_entity',
  $sql$select count(*) from public.students
    where profile_id = '00000000-0000-0000-0000-00000000000d'$sql$,
  0
);
select pg_temp.expect_error(
  'duplicate_enrollment_rejects_signup_atomically',
  $sql$insert into auth.users (id, email, raw_user_meta_data) values (
    '00000000-0000-0000-0000-00000000000e',
    'duplicate-signup@example.test',
    '{"enrollment_number":"ZZ99IF999"}'::jsonb
  )$sql$,
  '23505'
);

delete from auth.users
where id = '00000000-0000-0000-0000-00000000000d';

insert into auth.users (id, email) values
  ('00000000-0000-0000-0000-000000000001', 'student1@example.test'),
  ('00000000-0000-0000-0000-000000000002', 'student2@example.test'),
  ('00000000-0000-0000-0000-000000000003', 'student-shift@example.test'),
  ('00000000-0000-0000-0000-000000000004', 'student-nonmember@example.test'),
  ('00000000-0000-0000-0000-000000000005', 'cr1@example.test'),
  ('00000000-0000-0000-0000-000000000006', 'cr2@example.test'),
  ('00000000-0000-0000-0000-000000000007', 'teacher1@example.test'),
  ('00000000-0000-0000-0000-000000000008', 'teacher2@example.test'),
  ('00000000-0000-0000-0000-000000000009', 'teacher-b@example.test'),
  ('00000000-0000-0000-0000-00000000000a', 'admin@example.test'),
  ('00000000-0000-0000-0000-00000000000b', 'profile-without-student@example.test'),
  ('00000000-0000-0000-0000-00000000000c', 'auth-without-profile@example.test');

insert into public.departments (id, code, name) values
  ('10000000-0000-0000-0000-000000000001', 'A', 'Department A'),
  ('10000000-0000-0000-0000-000000000002', 'B', 'Department B');

insert into public.profiles (
  id, role, full_name, enrollment_number, department_id
) values
  ('00000000-0000-0000-0000-000000000001', 'student', 'Student One', 'ENR-001', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000002', 'student', 'Student Two', 'ENR-002', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000003', 'student', 'Other Shift', 'ENR-003', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000004', 'student', 'Nonmember', 'ENR-004', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000005', 'cr', 'CR One', 'ENR-005', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000006', 'cr', 'CR Two', 'ENR-006', '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000007', 'teacher', 'Teacher One', null, '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000008', 'teacher', 'Teacher Two', null, '10000000-0000-0000-0000-000000000001'),
  ('00000000-0000-0000-0000-000000000009', 'teacher', 'Teacher B', null, '10000000-0000-0000-0000-000000000002'),
  ('00000000-0000-0000-0000-00000000000a', 'admin', 'Admin', null, null),
  ('00000000-0000-0000-0000-00000000000b', 'student', 'Missing Student Entity', 'ENR-011', '10000000-0000-0000-0000-000000000001');

insert into public.classes (
  id, department_id, name, semester, academic_year
) values
  ('20000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 'A-1', 1, '2026-27'),
  ('20000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000001', 'A-2', 2, '2026-27'),
  ('20000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002', 'B-1', 1, '2026-27');

insert into public.shifts (id, class_id, name) values
  ('30000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', 'First'),
  ('30000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', 'Second'),
  ('30000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000002', 'First'),
  ('30000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000003', 'First');

insert into public.students (
  id, profile_id, class_id, shift_id, roll_number
) values
  ('40000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '1'),
  ('40000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', '1'),
  ('40000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000002', '1'),
  ('40000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '2'),
  ('40000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '3'),
  ('40000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000006', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', '2');

insert into public.teachers (id, profile_id, department_id) values
  ('50000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', '10000000-0000-0000-0000-000000000001'),
  ('50000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000008', '10000000-0000-0000-0000-000000000001'),
  ('50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000009', '10000000-0000-0000-0000-000000000002');

insert into public.subjects (id, department_id, code, name) values
  ('60000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 'A1', 'Subject A1'),
  ('60000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000001', 'A2', 'Subject A2'),
  ('60000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000001', 'A3', 'Subject A3'),
  ('60000000-0000-0000-0000-000000000004', '10000000-0000-0000-0000-000000000002', 'B1', 'Subject B1');

insert into public.practical_groups (id, class_id, shift_id, name) values
  ('45000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', 'Batch A');

insert into public.student_group_members (
  group_id, student_id, class_id, shift_id
) values
  ('45000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001'),
  ('45000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001');

insert into public.teacher_assignments (
  id, teacher_id, subject_id, class_id, shift_id, group_id
) values
  ('70000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null),
  ('70000000-0000-0000-0000-000000000002', '50000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null),
  ('70000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null),
  ('70000000-0000-0000-0000-000000000004', '50000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null),
  ('70000000-0000-0000-0000-000000000005', '50000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', null),
  ('70000000-0000-0000-0000-000000000006', '50000000-0000-0000-0000-000000000003', '60000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000004', null);

insert into public.staff_assignments (
  profile_id, subject_id, class_id, shift_id, group_id
) values
  ('00000000-0000-0000-0000-000000000005', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null),
  ('00000000-0000-0000-0000-000000000006', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', null),
  ('00000000-0000-0000-0000-000000000007', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null);

insert into public.timetable (
  id, teacher_assignment_id, class_id, shift_id, subject_id, teacher_id,
  entry_type, day_of_week, start_time, end_time
) values
  ('80000000-0000-0000-0000-000000000001', '70000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000001', 'lecture', 1, '10:00', '11:00'),
  ('80000000-0000-0000-0000-000000000002', '70000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000002', 'lecture', 2, '10:00', '11:00'),
  ('80000000-0000-0000-0000-000000000003', '70000000-0000-0000-0000-000000000006', '20000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000004', '60000000-0000-0000-0000-000000000004', '50000000-0000-0000-0000-000000000003', 'lecture', 1, '12:00', '13:00');

insert into public.attendance_sessions (
  id, subject_id, class_id, shift_id, group_id, created_by,
  started_at, expires_at, status, latitude, longitude, radius_meters
) values
  ('90000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null, '00000000-0000-0000-0000-000000000007', statement_timestamp() - interval '5 minutes', statement_timestamp() + interval '1 hour', 'active', null, null, null),
  ('90000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '45000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', statement_timestamp() - interval '5 minutes', statement_timestamp() + interval '1 hour', 'active', null, null, null),
  ('90000000-0000-0000-0000-000000000003', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null, '00000000-0000-0000-0000-000000000007', statement_timestamp() - interval '2 hours', statement_timestamp() - interval '1 hour', 'active', null, null, null),
  ('90000000-0000-0000-0000-000000000004', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null, '00000000-0000-0000-0000-000000000007', statement_timestamp() - interval '5 minutes', statement_timestamp() + interval '1 hour', 'closed', null, null, null),
  ('90000000-0000-0000-0000-000000000005', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null, '00000000-0000-0000-0000-000000000007', statement_timestamp() - interval '5 minutes', statement_timestamp() + interval '1 hour', 'active', 19.076, 72.8777, 100),
  ('90000000-0000-0000-0000-000000000006', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', null, '00000000-0000-0000-0000-000000000008', statement_timestamp() - interval '5 minutes', statement_timestamp() + interval '1 hour', 'active', null, null, null);

insert into public.cr_permissions (
  id, teacher_id, cr_id, permission, class_id, shift_id, subject_id,
  expires_at, created_at, revoked_at
) values
  ('b0000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', 'START_ATTENDANCE', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', statement_timestamp() + interval '1 hour', statement_timestamp(), null),
  ('b0000000-0000-0000-0000-000000000002', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', 'START_ATTENDANCE', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000002', statement_timestamp() - interval '1 hour', statement_timestamp() - interval '2 hours', null),
  ('b0000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', 'START_ATTENDANCE', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000003', statement_timestamp() + interval '1 hour', statement_timestamp(), statement_timestamp()),
  ('b0000000-0000-0000-0000-000000000004', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', 'CORRECT_ATTENDANCE', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', statement_timestamp() + interval '1 hour', statement_timestamp(), null),
  ('b0000000-0000-0000-0000-000000000005', '50000000-0000-0000-0000-000000000002', '40000000-0000-0000-0000-000000000006', 'START_ATTENDANCE', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003', '60000000-0000-0000-0000-000000000001', statement_timestamp() + interval '1 hour', statement_timestamp(), null),
  ('b0000000-0000-0000-0000-000000000006', '50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000005', 'REVOKE_TEST', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', statement_timestamp() + interval '1 hour', statement_timestamp(), null);

insert into public.notices (
  id, created_by, title, content, target_class_id, target_shift_id
) values
  ('c0000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', 'Global', 'Global notice', null, null),
  ('c0000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000007', 'A1', 'A1 notice', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001'),
  ('c0000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000008', 'A2', 'A2 notice', '20000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000003'),
  ('c0000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000009', 'B1', 'B1 notice', '20000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000004');

insert into public.subject_offerings (
  id, subject_id, class_id, shift_id, group_id, is_active
) values
  ('e1000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', null, true),
  ('e1000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000004', null, true);

insert into public.assignments (
  id, subject_id, subject_offering_id, created_by, title, description, due_at
) values
  ('d0000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', 'e1000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', 'Assignment A', 'A', statement_timestamp() + interval '1 day'),
  ('d0000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000004', 'e1000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000009', 'Assignment B', 'B', statement_timestamp() + interval '1 day');

insert into public.resources (
  id, subject_id, uploaded_by, title, storage_path, resource_type
) values
  ('d1000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', 'Resource A', 'a.pdf', 'pdf'),
  ('d1000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000009', 'Resource B', 'b.pdf', 'pdf');

insert into public.previous_papers (
  id, subject_id, uploaded_by, academic_year, storage_path
) values
  ('d2000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000007', '2025-26', 'a-paper.pdf'),
  ('d2000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000009', '2025-26', 'b-paper.pdf');

insert into public.curriculum (id, subject_id, topic, sequence) values
  ('d3000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', 'Topic A', 1),
  ('d3000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000004', 'Topic B', 1);

insert into public.notifications (
  id, recipient_id, type, title, message
) values
  ('e0000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', 'notice', 'Own', 'Own notification'),
  ('e0000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000002', 'notice', 'Other', 'Other notification');

select pg_temp.expect_error(
  'teacher_profile_cannot_back_student_entity',
  $sql$insert into public.students (profile_id, class_id, shift_id, roll_number)
    values (
      '00000000-0000-0000-0000-000000000007',
      '20000000-0000-0000-0000-000000000001',
      '30000000-0000-0000-0000-000000000001',
      '99'
    )$sql$,
  '23514'
);
select pg_temp.expect_error(
  'student_profile_cannot_back_teacher_entity',
  $sql$insert into public.teachers (profile_id, department_id)
    values (
      '00000000-0000-0000-0000-000000000001',
      '10000000-0000-0000-0000-000000000001'
    )$sql$,
  '23514'
);
select pg_temp.expect_error(
  'student_department_must_match_class_department',
  $sql$insert into public.students (profile_id, class_id, shift_id, roll_number)
    values (
      '00000000-0000-0000-0000-000000000002',
      '20000000-0000-0000-0000-000000000003',
      '30000000-0000-0000-0000-000000000004',
      '99'
    )$sql$,
  '23514'
);
select pg_temp.expect_error(
  'regular_student_cannot_receive_cr_permission',
  $sql$insert into public.cr_permissions (
      teacher_id, cr_id, permission, class_id, shift_id, subject_id, expires_at
    ) values (
      '50000000-0000-0000-0000-000000000001',
      '40000000-0000-0000-0000-000000000001',
      'START_ATTENDANCE',
      '20000000-0000-0000-0000-000000000001',
      '30000000-0000-0000-0000-000000000001',
      '60000000-0000-0000-0000-000000000001',
      statement_timestamp() + interval '1 hour'
    )$sql$,
  '23514'
);
select pg_temp.expect_error(
  'student_profile_department_cannot_drift_from_class',
  $sql$update public.profiles
    set department_id = '10000000-0000-0000-0000-000000000002'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '23514'
);
select pg_temp.expect_error(
  'student_profile_role_cannot_conflict_with_entity',
  $sql$update public.profiles
    set role = 'teacher'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '23514'
);

set local role authenticated;
select set_config('request.jwt.claim.role', 'authenticated', true);
select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-00000000000c', true);
select pg_temp.expect_count(
  'auth_user_without_profile_reads_no_profile',
  'select count(*) from public.profiles',
  0
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-00000000000b', true);
select pg_temp.expect_count(
  'student_profile_without_entity_reads_own_profile',
  'select count(*) from public.profiles',
  1
);
select pg_temp.expect_count(
  'student_profile_without_entity_reads_no_student',
  'select count(*) from public.students',
  0
);
reset role;

set local role anon;
select set_config('request.jwt.claim.sub', '', true);
select pg_temp.expect_error(
  'unauthenticated_table_access_denied',
  'select * from public.profiles',
  '42501'
);
select pg_temp.expect_error(
  'unauthenticated_rpc_access_denied',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000001', null, null, null, statement_timestamp()
  )$sql$,
  '42501'
);
reset role;

set local role authenticated;
select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000001', true);
select set_config('request.jwt.claim.role', 'authenticated', true);

select pg_temp.expect_value(
  'authenticated_student_resolves_from_auth_uid',
  'select private.current_student_id()::text',
  '40000000-0000-0000-0000-000000000001'
);
select pg_temp.expect_count(
  'student_reads_own_profile',
  $sql$select count(*) from public.profiles
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_count(
  'student_cannot_read_other_private_profile',
  $sql$select count(*) from public.profiles
    where id = '00000000-0000-0000-0000-000000000002'$sql$,
  0
);
select pg_temp.expect_count(
  'student_reads_own_student_row',
  $sql$select count(*) from public.students
    where id = '40000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_count(
  'student_cannot_read_other_student_row',
  $sql$select count(*) from public.students
    where id = '40000000-0000-0000-0000-000000000002'$sql$,
  0
);
select pg_temp.expect_error(
  'student_cannot_change_role',
  $sql$update public.profiles set role = 'admin'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_change_enrollment',
  $sql$update public.profiles set enrollment_number = 'FORGED'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_change_department',
  $sql$update public.profiles
    set department_id = '10000000-0000-0000-0000-000000000002'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_change_class',
  $sql$update public.students
    set class_id = '20000000-0000-0000-0000-000000000002'
    where id = '40000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_change_shift',
  $sql$update public.students
    set shift_id = '30000000-0000-0000-0000-000000000002'
    where id = '40000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_create_profile',
  $sql$insert into public.profiles (id, role, full_name, enrollment_number)
    values (gen_random_uuid(), 'student', 'Forged', 'FORGED')$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_create_student_row',
  $sql$insert into public.students (profile_id, class_id, shift_id, roll_number)
    values (
      '00000000-0000-0000-0000-000000000001',
      '20000000-0000-0000-0000-000000000001',
      '30000000-0000-0000-0000-000000000001',
      '99'
    )$sql$,
  '42501'
);

select set_config('request.jwt.claim.role', 'admin', true);
select pg_temp.expect_count(
  'forged_admin_claim_does_not_grant_admin_access',
  $sql$select count(*) from public.profiles
    where id = '00000000-0000-0000-0000-000000000009'$sql$,
  0
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000001');

select pg_temp.expect_count(
  'student_reads_relevant_subject_content',
  $sql$select count(*) from public.assignments
    where id = 'd0000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_count(
  'student_cannot_read_unrelated_subject_content',
  $sql$select count(*) from public.assignments
    where id = 'd0000000-0000-0000-0000-000000000002'$sql$,
  0
);
select pg_temp.expect_count(
  'student_reads_relevant_notice',
  $sql$select count(*) from public.notices
    where id = 'c0000000-0000-0000-0000-000000000002'$sql$,
  1
);
select pg_temp.expect_count(
  'student_cannot_read_unrelated_notice',
  $sql$select count(*) from public.notices
    where id = 'c0000000-0000-0000-0000-000000000003'$sql$,
  0
);
select pg_temp.expect_count(
  'user_reads_own_notification',
  $sql$select count(*) from public.notifications
    where id = 'e0000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_count(
  'user_cannot_read_other_notification',
  $sql$select count(*) from public.notifications
    where id = 'e0000000-0000-0000-0000-000000000002'$sql$,
  0
);
select pg_temp.expect_success(
  'user_marks_own_notification_read',
  $sql$update public.notifications set is_read = true
    where id = 'e0000000-0000-0000-0000-000000000001'$sql$
);
select pg_temp.expect_count(
  'user_cannot_update_other_notification',
  $sql$with changed as (
    update public.notifications set is_read = true
    where id = 'e0000000-0000-0000-0000-000000000002'
    returning 1
  ) select count(*) from changed$sql$,
  0
);
select pg_temp.expect_error(
  'forged_student_id_direct_attendance_insert_denied',
  $sql$insert into public.attendance_records (
    session_id, student_id, status, client_timestamp
  ) values (
    '90000000-0000-0000-0000-000000000001',
    '40000000-0000-0000-0000-000000000002',
    'present', statement_timestamp()
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'student_cannot_start_attendance',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_success(
  'valid_attendance_succeeds',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000001',
    null, null, null, statement_timestamp()
  )$sql$
);
select pg_temp.expect_count(
  'mark_attendance_uses_authenticated_student',
  $sql$select count(*) from public.attendance_records
    where session_id = '90000000-0000-0000-0000-000000000001'
      and student_id = '40000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_error(
  'duplicate_attendance_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000001',
    null, null, null, statement_timestamp()
  )$sql$,
  '23505'
);
select pg_temp.expect_error(
  'expired_session_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000003',
    null, null, null, statement_timestamp() - interval '90 minutes'
  )$sql$,
  '22023'
);
select pg_temp.expect_error(
  'closed_session_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000004',
    null, null, null, statement_timestamp()
  )$sql$,
  '22023'
);
select pg_temp.expect_error(
  'outside_geofence_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000005',
    20.0, 73.0, 5, statement_timestamp()
  )$sql$,
  '22023'
);
select pg_temp.expect_success(
  'inside_geofence_accepted',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000005',
    19.076, 72.8777, 5, statement_timestamp()
  )$sql$
);
select pg_temp.expect_error(
  'unauthorized_correction_rejected',
  $sql$select * from public.correct_attendance(
    (select id from public.attendance_records
      where session_id = '90000000-0000-0000-0000-000000000001'),
    'late'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'forged_corrected_by_direct_update_denied',
  $sql$update public.attendance_records
    set corrected_by = '00000000-0000-0000-0000-00000000000a',
        corrected_at = statement_timestamp()
    where session_id = '90000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000002', true);
select pg_temp.expect_error(
  'wrong_class_attendance_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000001',
    null, null, null, statement_timestamp()
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000003', true);
select pg_temp.expect_error(
  'wrong_shift_attendance_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000001',
    null, null, null, statement_timestamp()
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000004', true);
select pg_temp.expect_error(
  'wrong_practical_group_rejected',
  $sql$select * from public.mark_attendance(
    '90000000-0000-0000-0000-000000000002',
    null, null, null, statement_timestamp()
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000007', true);
select pg_temp.expect_value(
  'authenticated_teacher_resolves_from_auth_uid',
  'select private.current_teacher_id()::text',
  '50000000-0000-0000-0000-000000000001'
);
select pg_temp.expect_count(
  'teacher_reads_assigned_student',
  $sql$select count(*) from public.students
    where id = '40000000-0000-0000-0000-000000000001'$sql$,
  1
);
select pg_temp.expect_count(
  'teacher_cannot_read_out_of_scope_student',
  $sql$select count(*) from public.students
    where id = '40000000-0000-0000-0000-000000000002'$sql$,
  0
);
select pg_temp.expect_error(
  'teacher_cannot_change_protected_profile_fields',
  $sql$update public.profiles set department_id = null
    where id = '00000000-0000-0000-0000-000000000007'$sql$,
  '42501'
);
select pg_temp.expect_success(
  'teacher_operates_within_assignment_scope',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes',
    null,
    '80000000-0000-0000-0000-000000000001'
  )$sql$
);
select pg_temp.expect_error(
  'teacher_cannot_operate_outside_assignment_scope',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000004',
    '20000000-0000-0000-0000-000000000003',
    '30000000-0000-0000-0000-000000000004',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'teacher_cannot_impersonate_another_timetable_teacher',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes',
    null,
    '80000000-0000-0000-0000-000000000002'
  )$sql$,
  '42501'
);
select pg_temp.expect_success(
  'authorized_teacher_can_grant_permission',
  $sql$select * from public.grant_cr_permission(
    '40000000-0000-0000-0000-000000000005',
    'FUTURE_ACTION',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '1 hour',
    '60000000-0000-0000-0000-000000000001'
  )$sql$
);
select pg_temp.expect_error(
  'teacher_cannot_grant_invalid_cr_scope',
  $sql$select * from public.grant_cr_permission(
    '40000000-0000-0000-0000-000000000005',
    'START_ATTENDANCE',
    '20000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    statement_timestamp() + interval '1 hour',
    '60000000-0000-0000-0000-000000000001'
  )$sql$,
  '22023'
);
select pg_temp.expect_success(
  'authorized_teacher_correction_succeeds',
  $sql$select * from public.correct_attendance(
    (select id from public.attendance_records
      where session_id = '90000000-0000-0000-0000-000000000001'),
    'late'
  )$sql$
);
select pg_temp.expect_count(
  'teacher_correction_sets_authenticated_corrector',
  $sql$select count(*) from public.attendance_records
    where session_id = '90000000-0000-0000-0000-000000000001'
      and corrected_by = '00000000-0000-0000-0000-000000000007'$sql$,
  1
);
select pg_temp.expect_success(
  'authorized_teacher_can_revoke_permission',
  $sql$select * from public.revoke_cr_permission(
    'b0000000-0000-0000-0000-000000000006'
  )$sql$
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000009', true);
select pg_temp.expect_count(
  'teacher_b_cannot_read_department_a_student',
  $sql$select count(*) from public.students
    where id = '40000000-0000-0000-0000-000000000001'$sql$,
  0
);
select pg_temp.expect_error(
  'unauthorized_teacher_cannot_start_session',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'unauthorized_teacher_cannot_grant_permission',
  $sql$select * from public.grant_cr_permission(
    '40000000-0000-0000-0000-000000000005',
    'START_ATTENDANCE',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '1 hour',
    '60000000-0000-0000-0000-000000000001'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'unauthorized_teacher_cannot_revoke_permission',
  $sql$select * from public.revoke_cr_permission(
    'b0000000-0000-0000-0000-000000000001'
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000005', true);
select pg_temp.expect_success(
  'valid_cr_permission_starts_attendance',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$
);
select pg_temp.expect_error(
  'expired_cr_permission_rejected',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000002',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'revoked_cr_permission_rejected',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000003',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_error(
  'cr_cannot_operate_outside_permission_scope',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);
select pg_temp.expect_success(
  'authorized_cr_correction_succeeds',
  $sql$select * from public.correct_attendance(
    (select id from public.attendance_records
      where session_id = '90000000-0000-0000-0000-000000000001'),
    'present'
  )$sql$
);
select pg_temp.expect_count(
  'cr_correction_sets_authenticated_corrector',
  $sql$select count(*) from public.attendance_records
    where session_id = '90000000-0000-0000-0000-000000000001'
      and corrected_by = '00000000-0000-0000-0000-000000000005'$sql$,
  1
);
select pg_temp.expect_error(
  'cr_cannot_grant_permissions',
  $sql$select * from public.grant_cr_permission(
    '40000000-0000-0000-0000-000000000005',
    'START_ATTENDANCE',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '1 hour',
    '60000000-0000-0000-0000-000000000001'
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000006', true);
select pg_temp.expect_success(
  'second_cr_uses_own_permission',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    statement_timestamp() + interval '15 minutes'
  )$sql$
);
select pg_temp.expect_error(
  'cr_cannot_impersonate_other_cr_scope',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);

select set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-00000000000a', true);
select pg_temp.expect_value(
  'admin_role_comes_from_authenticated_profile',
  'select private.is_admin()::text',
  'true'
);
select pg_temp.expect_count(
  'admin_can_read_all_profiles',
  'select count(*) from public.profiles',
  (select count(*) from public.profiles)
);
select pg_temp.expect_count(
  'admin_can_read_cross_department_students',
  'select count(*) from public.students',
  (select count(*) from public.students)
);
select pg_temp.expect_error(
  'admin_still_cannot_directly_change_roles',
  $sql$update public.profiles set role = 'admin'
    where id = '00000000-0000-0000-0000-000000000001'$sql$,
  '42501'
);
select pg_temp.expect_error(
  'admin_without_teacher_or_cr_scope_cannot_start_attendance',
  $sql$select * from public.start_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    statement_timestamp() + interval '15 minutes'
  )$sql$,
  '42501'
);

reset role;

insert into pg_temp.security_test_results
select
  'mark_attendance_has_no_student_identity_parameter',
  position('student' in pg_get_function_identity_arguments(proc.oid)) = 0,
  pg_get_function_identity_arguments(proc.oid)
from pg_proc as proc
join pg_namespace as namespace on namespace.oid = proc.pronamespace
where namespace.nspname = 'public'
  and proc.proname = 'mark_attendance';

insert into pg_temp.security_test_results
select
  'start_session_has_no_teacher_or_cr_identity_parameter',
  position('teacher' in pg_get_function_identity_arguments(proc.oid)) = 0
    and position('cr_id' in pg_get_function_identity_arguments(proc.oid)) = 0,
  pg_get_function_identity_arguments(proc.oid)
from pg_proc as proc
join pg_namespace as namespace on namespace.oid = proc.pronamespace
where namespace.nspname = 'public'
  and proc.proname = 'start_attendance_session';

-- Unified staff authorization: CR and teacher labels must resolve through the
-- same assigned-scope predicate and remain denied outside that scope.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

select pg_temp.expect_value(
  'cr_has_unified_staff_role',
  $sql$select private.is_staff()::text$sql$,
  'true'
);

select pg_temp.expect_value(
  'cr_can_use_assigned_staff_scope',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'true'
);

select pg_temp.expect_value(
  'cr_cannot_use_unassigned_staff_scope',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'false'
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000007');

select pg_temp.expect_value(
  'teacher_has_unified_staff_role',
  $sql$select private.is_staff()::text$sql$,
  'true'
);

select pg_temp.expect_value(
  'teacher_can_use_assigned_staff_scope',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'true'
);

select pg_temp.expect_value(
  'teacher_cannot_use_unassigned_staff_scope',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'false'
);

-- ===========================================================================
-- Role-aware attendance authorization, lifecycle, and status vocabulary
-- (migration 20260930120000_attendance_authorization_and_lifecycle)
--
-- Scope model under test: a CR is scoped to a SHIFT (subject_id IS NULL on its
-- staff_assignments row), a teacher to a SHIFT plus a SUBJECT.
-- ===========================================================================

-- A-1 / First only offers Subject A1. Add Subject A2 so a shift-wide CR has more
-- than one subject to expand into.
select pg_temp.expect_success(
  'phase0_second_offering_in_same_shift',
  $sql$insert into public.subject_offerings (
    id, subject_id, class_id, shift_id, group_id, is_active
  ) values (
    'e1000000-0000-0000-0000-000000000003',
    '60000000-0000-0000-0000-000000000002',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    null,
    true
  )$sql$
);

-- A teacher is shift + subject, so a subject grant is mandatory.
select pg_temp.expect_error(
  'phase0_teacher_cannot_be_shift_wide',
  $sql$insert into public.staff_assignments (
    profile_id, subject_id, class_id, shift_id, group_id
  ) values (
    '00000000-0000-0000-0000-000000000007',
    null,
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    null
  )$sql$,
  '23514'
);

-- A CR may be shift-wide.
select pg_temp.expect_success(
  'phase0_cr_can_be_shift_wide',
  $sql$insert into public.staff_assignments (
    profile_id, subject_id, class_id, shift_id, group_id
  ) values (
    '00000000-0000-0000-0000-000000000005',
    null,
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    null
  )$sql$
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000007');

-- A teacher grant on A1 must not widen to A2 in the same shift.
select pg_temp.expect_value(
  'phase0_teacher_scope_stays_subject_bound',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000002',
    null
  )::text$sql$,
  'false'
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

-- The CR's shift-wide grant covers A2 even though it only ever named A1.
select pg_temp.expect_value(
  'phase0_cr_shift_wide_covers_other_subject',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000002',
    null
  )::text$sql$,
  'true'
);

-- Shift-wide must not leak into the other shift of the same class.
select pg_temp.expect_value(
  'phase0_cr_shift_wide_stays_in_shift',
  $sql$select private.staff_has_assignment(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000002',
    '60000000-0000-0000-0000-000000000002',
    null
  )::text$sql$,
  'false'
);

select pg_temp.expect_value(
  'phase0_cr_can_run_attendance_in_shift',
  $sql$select private.can_run_attendance(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000002',
    null
  )::text$sql$,
  'true'
);

-- The CR owns every subject of its (year, shift) even where a teacher also
-- holds a grant for that subject. Teacher assignments never narrow CR scope.
select pg_temp.expect_value(
  'phase0_cr_scope_ignores_teacher_grant',
  $sql$select private.can_run_attendance(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'true'
);

-- ...and that holds for every subject the shift offers, not just A1.
select pg_temp.expect_value(
  'phase0_cr_scope_covers_all_shift_subjects',
  $sql$select coalesce(
    bool_and(private.can_run_attendance(
      offering.class_id, offering.shift_id, offering.subject_id, offering.group_id
    )),
    false
  )::text
  from public.subject_offerings offering
  where offering.class_id = '20000000-0000-0000-0000-000000000001'
    and offering.shift_id = '30000000-0000-0000-0000-000000000001'
    and offering.is_active$sql$,
  'true'
);

-- Picker: the CR sees both subjects exactly once despite holding two grants.
select pg_temp.expect_value(
  'phase0_cr_picker_role',
  $sql$select (public.get_my_staff_assignments()) ->> 'role'$sql$,
  'cr'
);
select pg_temp.expect_value(
  'phase0_cr_picker_is_shift_scoped',
  $sql$select (public.get_my_staff_assignments()) ->> 'is_shift_scoped'$sql$,
  'true'
);
select pg_temp.expect_value(
  'phase0_cr_picker_dedupes_overlapping_grants',
  $sql$select (public.get_my_staff_assignments()) ->> 'scope_count'$sql$,
  '2'
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000007');

select pg_temp.expect_value(
  'phase0_teacher_picker_role',
  $sql$select (public.get_my_staff_assignments()) ->> 'role'$sql$,
  'teacher'
);
select pg_temp.expect_value(
  'phase0_teacher_picker_is_not_shift_scoped',
  $sql$select (public.get_my_staff_assignments()) ->> 'is_shift_scoped'$sql$,
  'false'
);
select pg_temp.expect_value(
  'phase0_teacher_picker_lists_only_own_subject',
  $sql$select (public.get_my_staff_assignments()) ->> 'scope_count'$sql$,
  '1'
);

-- A student has no attendance scope at all.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000001');

select pg_temp.expect_value(
  'phase0_student_cannot_run_attendance',
  $sql$select private.can_run_attendance(
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    '60000000-0000-0000-0000-000000000001',
    null
  )::text$sql$,
  'false'
);

select pg_temp.expect_value(
  'phase0_student_cannot_create_attendance_session',
  $sql$select (public.create_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    19.076,
    72.8777
  )) ->> 'code'$sql$,
  'UNAUTHORIZED'
);

select pg_temp.expect_value(
  'phase0_student_cannot_read_live_status',
  $sql$select (public.get_session_live_status(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'code'$sql$,
  'UNAUTHORIZED'
);

select pg_temp.expect_value(
  'phase0_student_cannot_read_roster',
  $sql$select (public.get_session_student_roster(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'code'$sql$,
  'UNAUTHORIZED'
);

-- The CR may create a session for a subject it was never individually granted.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

select pg_temp.expect_value(
  'phase0_cr_can_create_shift_wide_session',
  $sql$select (public.create_attendance_session(
    '60000000-0000-0000-0000-000000000002',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    19.076,
    72.8777
  )) ->> 'success'$sql$,
  'true'
);

select pg_temp.expect_value(
  'phase0_cr_can_read_live_status',
  $sql$select (public.get_session_live_status(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'success'$sql$,
  'true'
);

select pg_temp.expect_value(
  'phase0_cr_can_read_roster',
  $sql$select (public.get_session_student_roster(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'success'$sql$,
  'true'
);

-- CR Two owns A-2 / First, so it has no scope over the A-1 / First session.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000006');

select pg_temp.expect_value(
  'phase0_cr_blocked_from_other_scope_live_status',
  $sql$select (public.get_session_live_status(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'code'$sql$,
  'UNAUTHORIZED'
);

select pg_temp.expect_value(
  'phase0_cr_blocked_from_other_scope_roster',
  $sql$select (public.get_session_student_roster(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'code'$sql$,
  'UNAUTHORIZED'
);

-- Status vocabulary. 'manual_override' was never a status; it is a flag already
-- carried by corrected_by.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

select pg_temp.expect_value(
  'phase0_override_rejects_manual_override_status',
  $sql$select (public.cr_manual_override_attendance(
    '90000000-0000-0000-0000-000000000001',
    '40000000-0000-0000-0000-000000000001',
    'manual_override',
    'x'
  )) ->> 'code'$sql$,
  'INVALID_STATUS'
);

select pg_temp.expect_error(
  'phase0_table_rejects_manual_override_status',
  $sql$insert into public.attendance_records (
    session_id, student_id, status, marked_at, client_timestamp
  ) values (
    '90000000-0000-0000-0000-000000000001',
    '40000000-0000-0000-0000-000000000004',
    'manual_override',
    statement_timestamp(),
    statement_timestamp()
  )$sql$,
  '23514'
);

-- Guard against the assertion above passing on an unrelated trigger: a status
-- inside the vocabulary must still be accepted for the same row. Uses a
-- different session so it does not disturb the live-status counts asserted below.
select pg_temp.expect_success(
  'phase0_table_accepts_present_status',
  $sql$insert into public.attendance_records (
    session_id, student_id, status, marked_at, client_timestamp
  ) values (
    '90000000-0000-0000-0000-000000000005',
    '40000000-0000-0000-0000-000000000004',
    'present',
    statement_timestamp(),
    statement_timestamp()
  )$sql$
);

-- Open the correction window on the fixture session.
select pg_temp.expect_success(
  'phase0_open_override_window',
  $sql$update public.attendance_sessions
    set override_deadline = statement_timestamp() + interval '10 minutes'
    where id = '90000000-0000-0000-0000-000000000001'$sql$
);

select pg_temp.expect_value(
  'phase0_override_normalizes_case',
  $sql$select (public.cr_manual_override_attendance(
    '90000000-0000-0000-0000-000000000001',
    '40000000-0000-0000-0000-000000000001',
    'ABSENT',
    'Medical leave'
  )) ->> 'status'$sql$,
  'absent'
);

-- 'absent' is a recorded state, so it must not count towards presence.
select pg_temp.expect_value(
  'phase0_absent_not_counted_present',
  $sql$select (public.get_session_live_status(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'present_count'$sql$,
  '0'
);

-- The override is still detectable through corrected_by.
select pg_temp.expect_value(
  'phase0_absent_recorded_as_override',
  $sql$select attendee ->> 'is_override'
    from public.attendance_records record
    join lateral jsonb_array_elements(
      (public.get_session_live_status('90000000-0000-0000-0000-000000000001')) -> 'attendees'
    ) attendee on true
    where record.session_id = '90000000-0000-0000-0000-000000000001'
      and record.student_id = '40000000-0000-0000-0000-000000000001'$sql$,
  'true'
);

-- Lifecycle: the window must close before a session can be finalized.
select pg_temp.expect_value(
  'phase0_finalize_blocked_while_window_open',
  $sql$select (public.finalize_attendance_session(
    '90000000-0000-0000-0000-000000000001',
    'finalized'
  )) ->> 'code'$sql$,
  'WINDOW_OPEN'
);

select pg_temp.expect_success(
  'phase0_close_override_window',
  $sql$update public.attendance_sessions
    set override_deadline = statement_timestamp() - interval '1 minute'
    where id = '90000000-0000-0000-0000-000000000001'$sql$
);

select pg_temp.expect_value(
  'phase0_finalize_after_window',
  $sql$select (public.finalize_attendance_session(
    '90000000-0000-0000-0000-000000000001',
    'finalized'
  )) ->> 'status'$sql$,
  'finalized'
);

select pg_temp.expect_value(
  'phase0_finalize_is_idempotent',
  $sql$select (public.finalize_attendance_session(
    '90000000-0000-0000-0000-000000000001',
    'finalized'
  )) ->> 'code'$sql$,
  'ALREADY_CLOSED'
);

select pg_temp.expect_value(
  'phase0_finalize_rejects_unknown_target',
  $sql$select (public.finalize_attendance_session(
    '90000000-0000-0000-0000-000000000001',
    'banished'
  )) ->> 'code'$sql$,
  'INVALID_STATUS'
);

-- The CR may cancel before the window closes.
select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

select pg_temp.expect_value(
  'phase0_cancel_open_session',
  $sql$select (public.finalize_attendance_session(
    '90000000-0000-0000-0000-000000000002',
    'cancelled'
  )) ->> 'status'$sql$,
  'cancelled'
);

-- A poll must close an expired session even if nobody called finalize.
select pg_temp.expect_success(
  'phase0_reset_session_to_active',
  $sql$update public.attendance_sessions
    set status = 'active',
        override_deadline = statement_timestamp() - interval '1 minute'
    where id = '90000000-0000-0000-0000-000000000001'$sql$
);

select pg_temp.expect_value(
  'phase0_live_status_lazy_finalizes',
  $sql$select (public.get_session_live_status(
    '90000000-0000-0000-0000-000000000001'
  )) ->> 'status'$sql$,
  'finalized'
);

-- 'finalized' must count towards the student attendance denominator, otherwise
-- every finalized session silently inflates the percentage.
select pg_temp.expect_success(
  'phase0_isolate_single_finalized_session',
  $sql$update public.attendance_sessions
    set status = 'cancelled'
    where class_id = '20000000-0000-0000-0000-000000000001'
      and shift_id = '30000000-0000-0000-0000-000000000001'
      and subject_id = '60000000-0000-0000-0000-000000000001'
      and id <> '90000000-0000-0000-0000-000000000001'$sql$
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000001');

select pg_temp.expect_value(
  'phase0_analytics_counts_finalized_session',
  $sql$select (element ->> 'total_classes')
    from jsonb_array_elements(
      public.get_student_attendance_analytics() -> 'subject_attendance'
    ) as element
    where element ->> 'subject_name' = 'Subject A1'$sql$,
  '1'
);

-- ---------------------------------------------------------------------------
-- Accuracy-aware geofence.
-- The allowed radius carries the uncertainty of both fixes, so two devices
-- reading +-50m can sit 155m apart on paper while standing in the same room.
-- ---------------------------------------------------------------------------

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000005');

select pg_temp.expect_value(
  'accuracy_create_rejects_fix_worse_than_50m',
  $sql$select (public.create_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    19.076, 72.8777, 100.0, null, null, 66.0
  )) ->> 'code'$sql$,
  'LOCATION_ACCURACY_TOO_LOW'
);

select pg_temp.expect_value(
  'accuracy_create_accepts_fix_within_50m',
  $sql$select (public.create_attendance_session(
    '60000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    19.076, 72.8777, 100.0, null, null, 30.0
  )) ->> 'success'$sql$,
  'true'
);

insert into public.attendance_sessions (
  id, subject_id, class_id, shift_id, group_id, created_by,
  started_at, expires_at, status, latitude, longitude, radius_meters,
  accuracy_meters, session_code, duration_seconds, grace_seconds
) values (
  '90000000-0000-0000-0000-000000000009',
  '60000000-0000-0000-0000-000000000001',
  '20000000-0000-0000-0000-000000000001',
  '30000000-0000-0000-0000-000000000001',
  null,
  '00000000-0000-0000-0000-000000000007',
  statement_timestamp() - interval '5 minutes',
  statement_timestamp() + interval '1 hour',
  'active',
  19.076, 72.8777, 100, 50, 'JOIN01', 30, 5
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000001');

select pg_temp.expect_value(
  'geofence_accepts_155m_when_both_fixes_are_50m',
  $sql$select (public.join_attendance_session(
    'JOIN01', 19.0774, 72.8777, 50.0
  )) ->> 'code'$sql$,
  'MARKED_PRESENT'
);

select pg_temp.set_authenticated_user('00000000-0000-0000-0000-000000000004');

select pg_temp.expect_value(
  'geofence_still_rejects_222m_beyond_the_inflated_limit',
  $sql$select (public.join_attendance_session(
    'JOIN01', 19.078, 72.8777, 50.0
  )) ->> 'code'$sql$,
  'OUT_OF_RANGE'
);

select pg_temp.expect_value(
  'geofence_rejects_student_fix_worse_than_50m',
  $sql$select (public.join_attendance_session(
    'JOIN01', 19.076, 72.8777, 66.0
  )) ->> 'code'$sql$,
  'LOCATION_ACCURACY_TOO_LOW'
);

select pg_temp.expect_value(
  'geofence_grants_no_inflation_when_accuracy_is_omitted',
  $sql$select (public.join_attendance_session(
    'JOIN01', 19.0776, 72.8777, null
  )) ->> 'code'$sql$,
  'OUT_OF_RANGE'
);

select pg_temp.expect_value(
  'geofence_accepts_student_at_centre_with_good_fix',
  $sql$select (public.join_attendance_session(
    'JOIN01', 19.076, 72.8777, 30.0
  )) ->> 'code'$sql$,
  'MARKED_PRESENT'
);

select test_name, passed, detail
from pg_temp.security_test_results
order by test_name;

do $tests$
begin
  if exists (
    select 1
    from pg_temp.security_test_results
    where not passed
  ) then
    raise exception 'one or more RLS/RPC security tests failed';
  end if;
end;
$tests$;

rollback;
