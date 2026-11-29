-- Migration: 20260930130000_seed_academic_years_and_teachers.sql
--
-- Adds First Year and Second Year (Third Year already exists from the roster
-- seed), gives every class both shifts and the existing 6 IT subjects, and
-- seeds 4 teachers whose assignment matrix deliberately exercises the domain
-- rules:
--
--   * a CR owns every subject of its (year, shift) and is never narrowed by a
--     teacher's grant
--   * a teacher may hold many (year, shift, subject) rows
--   * both shifts of a year carry the same subject set
--
-- Teacher password: Teacher@123   Email: <address>
-- Student password: Student@123    Email: <enrollment_lower>@gpm.ac.in
--
-- Every statement looks up before inserting, so this file is safe to re-run.

-- ===========================================================================
-- 1. Classes (FY, SY) and their two shifts
-- ===========================================================================
do $$
declare
  v_dept_id uuid;
  v_class_id uuid;
  v_shift_id uuid;
  v_class record;
  v_shift record;
begin
  select id into v_dept_id from public.departments where code = 'IF' limit 1;
  if v_dept_id is null then
    insert into public.departments (code, name) values ('IF', 'Information Technology')
    returning id into v_dept_id;
  end if;

  for v_class in
    select * from (values
      ('FY - Information Technology', 1::smallint),
      ('SY - Information Technology', 3::smallint)
    ) as t(name, semester)
  loop
    select id into v_class_id
      from public.classes
     where department_id = v_dept_id
       and name = v_class.name
       and academic_year = '2026-27'
     limit 1;

    if v_class_id is null then
      insert into public.classes (department_id, name, semester, academic_year)
      values (v_dept_id, v_class.name, v_class.semester, '2026-27')
      returning id into v_class_id;
    end if;

    for v_shift in
      select * from (values ('First Shift'), ('Second Shift')) as s(name)
    loop
      select id into v_shift_id
        from public.shifts
       where class_id = v_class_id and name = v_shift.name
       limit 1;

      if v_shift_id is null then
        insert into public.shifts (class_id, name) values (v_class_id, v_shift.name)
        returning id into v_shift_id;
      end if;
    end loop;
  end loop;
end $$;

-- ===========================================================================
-- 2. Subject offerings: every class x every shift x all 6 subjects.
--    Both shifts of a year therefore offer an identical subject set.
-- ===========================================================================
do $$
declare
  v_class record;
  v_shift record;
  v_subject record;
begin
  for v_class in
    select id from public.classes where academic_year = '2026-27'
  loop
    for v_shift in
      select id from public.shifts where class_id = v_class.id
    loop
      for v_subject in select id from public.subjects loop
        insert into public.subject_offerings (subject_id, class_id, shift_id, group_id, is_active)
        values (v_subject.id, v_class.id, v_shift.id, null, true)
        on conflict do nothing;
      end loop;
    end loop;
  end loop;
end $$;

-- ===========================================================================
-- 3. Four teachers (auth + profile). Attendance reads staff_assignments only,
--    so no rows are needed in public.teachers or public.teacher_assignments.
-- ===========================================================================
do $$
declare
  v_dept_id uuid;
  v_teacher record;
  v_user_id uuid;
begin
  select id into v_dept_id from public.departments where code = 'IF' limit 1;

  for v_teacher in
    select * from (values
      ('asha.menon@gpm.ac.in',  'Dr. Asha Menon'),
      ('rahul.desai@gpm.ac.in', 'Prof. Rahul Desai'),
      ('sneha.iyer@gpm.ac.in',  'Ms. Sneha Iyer'),
      ('vikram.rao@gpm.ac.in',  'Mr. Vikram Rao')
    ) as t(email, full_name)
  loop
    v_user_id := extensions.uuid_generate_v5(
      extensions.uuid_ns_url(),
      'https://mygpm.ac.in/teacher/' || v_teacher.email
    );

    insert into auth.users (
      id, instance_id, email, encrypted_password, email_confirmed_at,
      raw_app_meta_data, raw_user_meta_data, aud, role, created_at, updated_at
    ) values (
      v_user_id, '00000000-0000-0000-0000-000000000000', v_teacher.email,
      extensions.crypt('Teacher@123', extensions.gen_salt('bf')), now(),
      '{"provider":"email","providers":["email"]}'::jsonb,
      jsonb_build_object('full_name', v_teacher.full_name, 'role', 'teacher'),
      'authenticated', 'authenticated', now(), now()
    ) on conflict (id) do update set email = excluded.email, updated_at = now();

    insert into public.profiles (
      id, role, full_name, enrollment_number, department_id, created_at, updated_at
    ) values (
      v_user_id, 'teacher', v_teacher.full_name, null, v_dept_id, now(), now()
    ) on conflict (id) do update
      set role = excluded.role,
          full_name = excluded.full_name,
          department_id = excluded.department_id,
          updated_at = now();
  end loop;
end $$;

-- ===========================================================================
-- 4. Assignment matrix. One row per (teacher, year, shift, subject).
--
--    Asha  : 1 subject x 3 years x 2 shifts  -> multi-year, multi-shift
--    Rahul : 3 subjects x 1 year x 2 shifts  -> multi-subject, multi-shift
--    Sneha : 1 subject x 2 years x DIFFERENT shifts
--    Vikram : 1 subject x 1 year x 1 shift   -> minimum viable grant
--
--    Asha and Rahul both teach in TY Second Shift, where a CR already holds a
--    shift-wide grant, so the CR/teacher overlap is exercised on real data.
-- ===========================================================================
do $$
declare
  v_profile_id uuid;
  v_class_id uuid;
  v_shift_id uuid;
  v_subject_id uuid;
  v_row record;
begin
  for v_row in
    select * from (values
      -- Asha Menon: Mobile Application Development, every year, both shifts
      ('asha.menon@gpm.ac.in',  'FY - Information Technology', 'First Shift',  'CO23604'),
      ('asha.menon@gpm.ac.in',  'FY - Information Technology', 'Second Shift', 'CO23604'),
      ('asha.menon@gpm.ac.in',  'SY - Information Technology', 'First Shift',  'CO23604'),
      ('asha.menon@gpm.ac.in',  'SY - Information Technology', 'Second Shift', 'CO23604'),
      ('asha.menon@gpm.ac.in',  'TY - Information Technology', 'First Shift',  'CO23604'),
      ('asha.menon@gpm.ac.in',  'TY - Information Technology', 'Second Shift', 'CO23604'),

      -- Rahul Desai: three subjects, Third Year, both shifts
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'First Shift',  'IT23109'),
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'Second Shift', 'IT23109'),
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'First Shift',  'IT23110'),
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'Second Shift', 'IT23110'),
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'First Shift',  'IT23204'),
      ('rahul.desai@gpm.ac.in', 'TY - Information Technology', 'Second Shift', 'IT23204'),

      -- Sneha Iyer: Cloud Computing in FY first shift and SY second shift
      ('sneha.iyer@gpm.ac.in',  'FY - Information Technology', 'First Shift',  'IT23110'),
      ('sneha.iyer@gpm.ac.in',  'SY - Information Technology', 'Second Shift', 'IT23110'),

      -- Vikram Rao: single subject, single shift
      ('vikram.rao@gpm.ac.in',  'TY - Information Technology', 'First Shift',  'IT23113')
    ) as t(email, class_name, shift_name, subject_code)
  loop
    select id into v_profile_id from public.profiles where id =
      (select id from auth.users where email = v_row.email limit 1);
    if v_profile_id is null then
      v_profile_id := extensions.uuid_generate_v5(
        extensions.uuid_ns_url(), 'https://mygpm.ac.in/teacher/' || v_row.email);
    end if;

    select id into v_class_id from public.classes
     where name = v_row.class_name and academic_year = '2026-27' limit 1;

    select id into v_shift_id from public.shifts
     where class_id = v_class_id and name = v_row.shift_name limit 1;

    select id into v_subject_id from public.subjects
     where code = v_row.subject_code limit 1;

    if v_profile_id is null or v_class_id is null or v_shift_id is null or v_subject_id is null then
      raise exception 'cannot resolve scope for %', v_row.email;
    end if;

    if not exists (
      select 1 from public.staff_assignments
       where profile_id = v_profile_id
         and class_id = v_class_id
         and shift_id = v_shift_id
         and subject_id = v_subject_id
         and group_id is null
    ) then
      insert into public.staff_assignments (profile_id, subject_id, class_id, shift_id, group_id)
      values (v_profile_id, v_subject_id, v_class_id, v_shift_id, null);
    end if;
  end loop;
end $$;

-- ===========================================================================
-- 5. Student rosters for FY and SY, so a teacher's session has someone to mark.
--    10 students per shift. TY keeps its official 141.
-- ===========================================================================
do $$
declare
  v_dept_id uuid;
  v_class record;
  v_shift record;
  v_user_id uuid;
  v_enrollment text;
  v_email text;
  v_name text;
  v_year_code text;
  v_shift_code text;
  v_offset int;
  v_first constant text[] := array[
    'Aarav','Diya','Kabir','Ishaan','Myra','Reyansh','Anaya','Vivaan','Aryan','Saanvi'];
  v_last constant text[] := array[
    'Shah','Patel','Mehta','Singh','Sharma','Verma','Nair','Iyer','Joshi','Rao'];
begin
  select id into v_dept_id from public.departments where code = 'IF' limit 1;

  for v_class in
    select id, name from public.classes
     where name in ('FY - Information Technology', 'SY - Information Technology')
  loop
    v_year_code := case when v_class.name like 'FY%' then 'FY' else 'SY' end;
    v_offset     := case when v_class.name like 'FY%' then 0 else 5 end;

    for v_shift in select id, name from public.shifts where class_id = v_class.id loop
      v_shift_code := case when v_shift.name like 'First%' then '1' else '2' end;

      for i in 1..10 loop
        v_enrollment := v_year_code || v_shift_code || 'IF' || lpad(i::text, 3, '0');
        v_email       := lower(v_enrollment) || '@gpm.ac.in';
        v_name        := v_first[(((i - 1) + v_offset) % 10) + 1]
                      || ' ' || v_last[((i + v_offset) % 10) + 1];

        v_user_id := extensions.uuid_generate_v5(
          extensions.uuid_ns_url(),
          'https://mygpm.ac.in/student/' || v_enrollment
        );

        insert into auth.users (
          id, instance_id, email, encrypted_password, email_confirmed_at,
          raw_app_meta_data, raw_user_meta_data, aud, role, created_at, updated_at
        ) values (
          v_user_id, '00000000-0000-0000-0000-000000000000', v_email,
          extensions.crypt('Student@123', extensions.gen_salt('bf')), now(),
          '{"provider":"email","providers":["email"]}'::jsonb,
          jsonb_build_object('full_name', v_name, 'role', 'student'),
          'authenticated', 'authenticated', now(), now()
        ) on conflict (id) do update set email = excluded.email, updated_at = now();

        insert into public.profiles (
          id, role, full_name, enrollment_number, department_id, created_at, updated_at
        ) values (
          v_user_id, 'student', v_name, v_enrollment, v_dept_id, now(), now()
        ) on conflict (id) do update
          set role = excluded.role,
              full_name = excluded.full_name,
              enrollment_number = excluded.enrollment_number,
              department_id = excluded.department_id,
              updated_at = now();

        if not exists (select 1 from public.students where profile_id = v_user_id) then
          insert into public.students (profile_id, class_id, shift_id, roll_number, status)
          values (v_user_id, v_class.id, v_shift.id, i::text, 'active');
        end if;
      end loop;
    end loop;
  end loop;
end $$;

-- ===========================================================================
-- 6. One CR per new year, mirroring the Third Year CR: a student profile with
--    role='cr' holding a shift-wide staff_assignments row. The TY CR sits on
--    Second Shift, so FY takes First Shift to cover both.
-- ===========================================================================
do $$
declare
  v_dept_id uuid;
  v_cr record;
  v_class_id uuid;
  v_shift_id uuid;
  v_user_id uuid;
begin
  select id into v_dept_id from public.departments where code = 'IF' limit 1;

  for v_cr in
    select * from (values
      ('cr.fy.first@gpm.ac.in',  'Riya Kothari',  'FY - Information Technology',
       'First Shift',  'FYCR001', 'FYCR'),
      ('cr.sy.second@gpm.ac.in', 'Aman Trivedi',  'SY - Information Technology',
       'Second Shift', 'SYCR001', 'SYCR')
    ) as t(email, full_name, class_name, shift_name, enrollment, roll_prefix)
  loop
    v_user_id := extensions.uuid_generate_v5(
      extensions.uuid_ns_url(), 'https://mygpm.ac.in/cr/' || v_cr.email);

    insert into auth.users (
      id, instance_id, email, encrypted_password, email_confirmed_at,
      raw_app_meta_data, raw_user_meta_data, aud, role, created_at, updated_at
    ) values (
      v_user_id, '00000000-0000-0000-0000-000000000000', v_cr.email,
      extensions.crypt('Student@123', extensions.gen_salt('bf')), now(),
      '{"provider":"email","providers":["email"]}'::jsonb,
      jsonb_build_object('full_name', v_cr.full_name, 'role', 'cr'),
      'authenticated', 'authenticated', now(), now()
    ) on conflict (id) do update set email = excluded.email, updated_at = now();

    insert into public.profiles (
      id, role, full_name, enrollment_number, department_id, created_at, updated_at
    ) values (
      v_user_id, 'cr', v_cr.full_name, v_cr.enrollment, v_dept_id, now(), now()
    ) on conflict (id) do update
      set role = excluded.role,
          full_name = excluded.full_name,
          enrollment_number = excluded.enrollment_number,
          department_id = excluded.department_id,
          updated_at = now();

    select id into v_class_id from public.classes
     where name = v_cr.class_name and academic_year = '2026-27' limit 1;
    select id into v_shift_id from public.shifts
     where class_id = v_class_id and name = v_cr.shift_name limit 1;

    -- The CR is also a student of that class, exactly like the TY CR.
    if not exists (select 1 from public.students where profile_id = v_user_id) then
      insert into public.students (profile_id, class_id, shift_id, roll_number, status)
      values (v_user_id, v_class_id, v_shift_id, '99', 'active');
    end if;

    -- Shift-wide grant: subject_id IS NULL means "every subject of this shift".
    if not exists (
      select 1 from public.staff_assignments
       where profile_id = v_user_id
         and class_id = v_class_id
         and shift_id = v_shift_id
         and subject_id is null
    ) then
      insert into public.staff_assignments (profile_id, subject_id, class_id, shift_id, group_id)
      values (v_user_id, null, v_class_id, v_shift_id, null);
    end if;
  end loop;
end $$;
