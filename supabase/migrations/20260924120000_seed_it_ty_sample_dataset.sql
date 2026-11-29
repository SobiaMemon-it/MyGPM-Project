-- Migration: 20260924120000_seed_it_ty_sample_dataset.sql
-- Seed Government Polytechnic Mumbai - IT TY (Semester 5) curriculum, timetable, notices & resources

do $$
declare
  v_dept_id uuid;
  v_class_id uuid;
  v_shift_fs_id uuid;
  v_shift_ss_id uuid;
  v_sub_cc_id uuid;
  v_sub_mad_id uuid;
  v_sub_stqa_id uuid;
  v_sub_nis_id uuid;
  v_sub_proj_id uuid;
  v_sub_mooc_id uuid;
  v_so_cc_fs uuid;
  v_so_mad_fs uuid;
  v_so_stqa_fs uuid;
  v_so_nis_fs uuid;
  v_so_proj_fs uuid;
  v_so_mooc_fs uuid;
  v_first_profile_id uuid;
begin
  -- 1. Department
  select id into v_dept_id from public.departments where code = 'IF' or name ilike '%Information Technology%' limit 1;
  if v_dept_id is null then
    insert into public.departments (code, name) values ('IF', 'Information Technology') returning id into v_dept_id;
  end if;

  -- 2. Class
  select id into v_class_id from public.classes where department_id = v_dept_id and semester = 5 and academic_year = '2026-27' limit 1;
  if v_class_id is null then
    insert into public.classes (department_id, name, semester, academic_year)
    values (v_dept_id, 'TY - Information Technology', 5, '2026-27')
    returning id into v_class_id;
  end if;

  -- 3. Shifts
  select id into v_shift_fs_id from public.shifts where class_id = v_class_id and name = 'First Shift' limit 1;
  if v_shift_fs_id is null then
    insert into public.shifts (class_id, name) values (v_class_id, 'First Shift') returning id into v_shift_fs_id;
  end if;

  select id into v_shift_ss_id from public.shifts where class_id = v_class_id and name = 'Second Shift' limit 1;
  if v_shift_ss_id is null then
    insert into public.shifts (class_id, name) values (v_class_id, 'Second Shift') returning id into v_shift_ss_id;
  end if;

  -- 4. Subjects
  -- CC
  select id into v_sub_cc_id from public.subjects where department_id = v_dept_id and code = 'IT23110' limit 1;
  if v_sub_cc_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'IT23110', 'Cloud Computing', true) returning id into v_sub_cc_id;
  end if;

  -- MAD
  select id into v_sub_mad_id from public.subjects where department_id = v_dept_id and code = 'CO23604' limit 1;
  if v_sub_mad_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'CO23604', 'Mobile Application Development', true) returning id into v_sub_mad_id;
  end if;

  -- STQA
  select id into v_sub_stqa_id from public.subjects where department_id = v_dept_id and code = 'IT23204' limit 1;
  if v_sub_stqa_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'IT23204', 'Software Testing and Quality Assurance', true) returning id into v_sub_stqa_id;
  end if;

  -- NIS
  select id into v_sub_nis_id from public.subjects where department_id = v_dept_id and code = 'IT23109' limit 1;
  if v_sub_nis_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'IT23109', 'Network and Information Security', true) returning id into v_sub_nis_id;
  end if;

  -- Project
  select id into v_sub_proj_id from public.subjects where department_id = v_dept_id and code = 'IT23112' limit 1;
  if v_sub_proj_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'IT23112', 'Major Project', true) returning id into v_sub_proj_id;
  end if;

  -- MOOC
  select id into v_sub_mooc_id from public.subjects where department_id = v_dept_id and code = 'IT23113' limit 1;
  if v_sub_mooc_id is null then
    insert into public.subjects (department_id, code, name, is_practical) values (v_dept_id, 'IT23113', 'MOOC Course', false) returning id into v_sub_mooc_id;
  end if;

  -- 5. Subject Offerings for First Shift
  insert into public.subject_offerings (subject_id, class_id, shift_id, is_active)
  values
    (v_sub_cc_id, v_class_id, v_shift_fs_id, true),
    (v_sub_mad_id, v_class_id, v_shift_fs_id, true),
    (v_sub_stqa_id, v_class_id, v_shift_fs_id, true),
    (v_sub_nis_id, v_class_id, v_shift_fs_id, true),
    (v_sub_proj_id, v_class_id, v_shift_fs_id, true),
    (v_sub_mooc_id, v_class_id, v_shift_fs_id, true)
  on conflict (subject_id, class_id, shift_id, group_id) do nothing;

  -- Subject Offerings for Second Shift
  insert into public.subject_offerings (subject_id, class_id, shift_id, is_active)
  values
    (v_sub_cc_id, v_class_id, v_shift_ss_id, true),
    (v_sub_mad_id, v_class_id, v_shift_ss_id, true),
    (v_sub_stqa_id, v_class_id, v_shift_ss_id, true),
    (v_sub_nis_id, v_class_id, v_shift_ss_id, true),
    (v_sub_proj_id, v_class_id, v_shift_ss_id, true),
    (v_sub_mooc_id, v_class_id, v_shift_ss_id, true)
  on conflict (subject_id, class_id, shift_id, group_id) do nothing;

  -- Get offering IDs for resources & assignments
  select id into v_so_cc_fs from public.subject_offerings where subject_id = v_sub_cc_id and class_id = v_class_id and shift_id = v_shift_fs_id limit 1;
  select id into v_so_mad_fs from public.subject_offerings where subject_id = v_sub_mad_id and class_id = v_class_id and shift_id = v_shift_fs_id limit 1;
  select id into v_so_stqa_fs from public.subject_offerings where subject_id = v_sub_stqa_id and class_id = v_class_id and shift_id = v_shift_fs_id limit 1;
  select id into v_so_nis_fs from public.subject_offerings where subject_id = v_sub_nis_id and class_id = v_class_id and shift_id = v_shift_fs_id limit 1;

  -- Profile reference for seeds
  select id into v_first_profile_id from public.profiles limit 1;

  -- 6. Clean existing timetable for this class and repopulate cleanly
  delete from public.timetable where class_id = v_class_id;

  -- Timetable First Shift (TYFS)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, entry_type, room)
  values
    -- Monday
    (v_class_id, v_shift_fs_id, v_sub_cc_id, 1, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad_id, 1, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa_id, 1, '11:00', '13:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa_id, 1, '13:30', '15:30', 'practical', 'Lab 301'),
    -- Tuesday
    (v_class_id, v_shift_fs_id, v_sub_cc_id, 2, '09:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad_id, 2, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis_id, 2, '11:00', '13:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis_id, 2, '13:30', '15:30', 'practical', 'Lab 301'),
    -- Wednesday
    (v_class_id, v_shift_fs_id, v_sub_mad_id, 3, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa_id, 3, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad_id, 3, '11:00', '13:00', 'practical', 'CET Lab'),
    (v_class_id, v_shift_fs_id, v_sub_proj_id, 3, '13:30', '15:30', 'practical', 'Project Lab'),
    -- Thursday
    (v_class_id, v_shift_fs_id, v_sub_nis_id, 4, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_cc_id, 4, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_cc_id, 4, '11:00', '13:00', 'practical', 'Lab 301'),
    (v_class_id, v_shift_fs_id, v_sub_mooc_id, 4, '13:30', '15:30', 'lecture', 'Room 210'),
    -- Friday
    (v_class_id, v_shift_fs_id, v_sub_cc_id, 5, '08:00', '09:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_mad_id, 5, '09:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_stqa_id, 5, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_nis_id, 5, '11:00', '12:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_fs_id, v_sub_proj_id, 5, '12:00', '14:00', 'practical', 'Project Lab');

  -- Timetable Second Shift (TYSS)
  insert into public.timetable (class_id, shift_id, subject_id, day_of_week, start_time, end_time, entry_type, room)
  values
    -- Monday
    (v_class_id, v_shift_ss_id, v_sub_proj_id, 1, '11:00', '13:00', 'practical', 'Project Lab'),
    (v_class_id, v_shift_ss_id, v_sub_mooc_id, 1, '13:30', '17:30', 'lecture', 'Room 210'),
    -- Tuesday
    (v_class_id, v_shift_ss_id, v_sub_cc_id, 2, '08:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_nis_id, 2, '10:00', '12:00', 'practical', 'Lab 301'),
    (v_class_id, v_shift_ss_id, v_sub_mad_id, 2, '12:00', '13:00', 'practical', 'CET Lab'),
    (v_class_id, v_shift_ss_id, v_sub_stqa_id, 2, '13:30', '14:30', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_stqa_id, 2, '14:30', '16:30', 'practical', 'CET Lab'),
    -- Wednesday
    (v_class_id, v_shift_ss_id, v_sub_stqa_id, 3, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_cc_id, 3, '11:00', '13:00', 'practical', 'Lab 301'),
    (v_class_id, v_shift_ss_id, v_sub_mad_id, 3, '13:30', '15:30', 'lecture', 'Room 210'),
    -- Thursday
    (v_class_id, v_shift_ss_id, v_sub_mad_id, 4, '08:00', '10:00', 'practical', 'CET Lab'),
    (v_class_id, v_shift_ss_id, v_sub_nis_id, 4, '10:00', '12:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_cc_id, 4, '12:00', '13:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_proj_id, 4, '13:30', '15:30', 'practical', 'Project Lab'),
    -- Friday
    (v_class_id, v_shift_ss_id, v_sub_stqa_id, 5, '08:00', '09:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_nis_id, 5, '09:00', '10:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_cc_id, 5, '10:00', '11:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_mad_id, 5, '11:00', '12:00', 'lecture', 'Room 210'),
    (v_class_id, v_shift_ss_id, v_sub_proj_id, 5, '12:00', '14:00', 'practical', 'Project Lab');

  -- 7. Sample Scoped Notices
  if v_first_profile_id is not null then
    insert into public.notices (created_by, target_department_id, target_class_id, target_semester, category, priority, title, content, drive_url, published_at)
    values
      (
        v_first_profile_id,
        v_dept_id,
        v_class_id,
        5,
        'exam',
        'important',
        'Odd Term 2026-27 Final Practical Exam Schedule',
        'The practical examination for TY Semester 5 will commence from 24th October 2026.',
        'https://drive.google.com/file/d/sample_exam_schedule/view',
        now()
      ),
      (
        v_first_profile_id,
        v_dept_id,
        v_class_id,
        5,
        'academic',
        'normal',
        'Major Project Synopsis Submission Deadline',
        'All final year students must submit their Major Project (IT23112) synopsis before Friday, 3:30 PM.',
        'https://drive.google.com/file/d/sample_project_guidelines/view',
        now() - interval '1 day'
      );

    -- 8. Sample Resources
    if v_so_cc_fs is not null then
      insert into public.resources (subject_id, subject_offering_id, uploaded_by, title, storage_path, resource_type, drive_url, is_pinned, description, published_at)
      values
        (v_sub_cc_id, v_so_cc_fs, v_first_profile_id, 'Cloud Computing Unit 1 - Introduction', 'drive://sample_cc_unit1', 'PDF', 'https://drive.google.com/file/d/sample_cc_unit1/view', true, 'Complete theory notes and architectural diagrams for Unit 1.', now());
    end if;

    if v_so_mad_fs is not null then
      insert into public.resources (subject_id, subject_offering_id, uploaded_by, title, storage_path, resource_type, drive_url, is_pinned, description, published_at)
      values
        (v_sub_mad_id, v_so_mad_fs, v_first_profile_id, 'Android Jetpack Compose Guide', 'drive://sample_mad_guide', 'PDF', 'https://drive.google.com/file/d/sample_mad_guide/view', true, 'Step-by-step practical manual for Mobile App Development labs.', now());
    end if;

    -- 9. Sample Assignments
    if v_so_mad_fs is not null then
      insert into public.assignments (subject_id, subject_offering_id, created_by, title, description, due_at, drive_url, published_at)
      values
        (v_sub_mad_id, v_so_mad_fs, v_first_profile_id, 'Assignment 1: State Management in Compose', 'Create a reactive profile editing flow using StateFlow.', now() + interval '7 days', 'https://drive.google.com/file/d/sample_assignment/view', now());
    end if;

    -- 10. College Hub Links
    insert into public.college_links (title, subtitle, url, icon_key, display_order, created_by)
    values
      ('Student Portal / MIS-GPM', 'Check grades, exam forms, and fee receipts', 'https://mis.gpmumbai.ac.in', 'mis_portal', 1, v_first_profile_id),
      ('Official College Website', 'Government Polytechnic Mumbai news & notices', 'https://www.gpmumbai.ac.in', 'college_website', 2, v_first_profile_id),
      ('Examination Portal', 'Curriculum, seat numbers & results portal', 'https://exam.gpmumbai.ac.in', 'exam_portal', 3, v_first_profile_id),
      ('Training & Placement Cell', 'Internships, campus drives & career guidance', 'https://placement.gpmumbai.ac.in', 'placements', 4, v_first_profile_id)
    on conflict do nothing;
  end if;

end $$;
