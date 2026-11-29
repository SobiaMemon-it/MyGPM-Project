do $$
begin
  if exists (
    select 1
    from public.classes
    group by department_id, semester, btrim(academic_year)
    having count(*) > 1
  ) then
    raise exception 'multiple classes exist for the same department, semester, and academic year'
      using errcode = '23514';
  end if;
end;
$$;

update public.classes
set academic_year = btrim(academic_year)
where academic_year is distinct from btrim(academic_year);

alter table public.classes
  add constraint classes_academic_year_normalized
  check (academic_year = btrim(academic_year));

alter table public.classes
  add constraint classes_academic_scope_key
  unique (department_id, semester, academic_year);

comment on table public.classes is
  'Internal academic cohort/scope for department, semester, and academic year; not a scheduled lecture.';

comment on column public.classes.name is
  'Administrative label for the academic scope; not part of student-entered identity.';

create function public.get_student_profile_setup_options()
returns table (
  department_id uuid,
  department_code text,
  department_name text,
  semester smallint,
  academic_year text,
  shift_id uuid,
  shift_name text
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if not exists (
    select 1 from public.profiles
    where id = auth.uid() and role = 'student'
  ) then
    raise exception 'student profile required' using errcode = '42501';
  end if;

  if exists (select 1 from public.students where profile_id = auth.uid()) then
    raise exception 'student profile is already complete' using errcode = '42501';
  end if;

  return query
  select
    department.id,
    department.code,
    department.name,
    class.semester,
    class.academic_year,
    shift.id,
    shift.name
  from public.departments as department
  join public.classes as class on class.department_id = department.id
  join public.shifts as shift on shift.class_id = class.id
  order by department.name, class.semester, class.academic_year, shift.name;
end;
$$;

create function public.complete_student_profile(
  p_full_name text,
  p_department_id uuid,
  p_semester smallint,
  p_academic_year text,
  p_shift_id uuid,
  p_roll_number text
)
returns public.students
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_profile public.profiles;
  v_student public.students;
  v_class_id uuid;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  select * into v_profile
  from public.profiles
  where id = auth.uid()
  for update;

  if not found or v_profile.role <> 'student' then
    raise exception 'student profile required' using errcode = '42501';
  end if;

  if v_profile.enrollment_number is null then
    raise exception 'student enrollment number is missing' using errcode = '23514';
  end if;

  if exists (select 1 from public.students where profile_id = auth.uid()) then
    raise exception 'student profile is already complete' using errcode = '23505';
  end if;

  if p_full_name is null or btrim(p_full_name) = ''
     or p_semester is null or p_semester <= 0
     or p_academic_year is null or btrim(p_academic_year) = ''
     or p_roll_number is null or btrim(p_roll_number) = '' then
    raise exception 'required profile data is missing' using errcode = '22023';
  end if;

  select id into v_class_id
  from public.classes
  where department_id = p_department_id
    and semester = p_semester
    and academic_year = btrim(p_academic_year);

  if v_class_id is null or not exists (
    select 1 from public.shifts
    where id = p_shift_id and class_id = v_class_id
  ) then
    raise exception 'selected academic data is invalid' using errcode = '23503';
  end if;

  update public.profiles
  set full_name = btrim(p_full_name),
      department_id = p_department_id,
      updated_at = statement_timestamp()
  where id = auth.uid();

  insert into public.students (profile_id, class_id, shift_id, roll_number)
  values (auth.uid(), v_class_id, p_shift_id, btrim(p_roll_number))
  returning * into v_student;

  return v_student;
exception
  when unique_violation then
    if exists (
      select 1 from public.students
      where shift_id = p_shift_id and roll_number = btrim(p_roll_number)
    ) then
      raise exception 'roll number is already in use for this shift' using errcode = '23505';
    end if;
    raise;
end;
$$;

revoke all on function public.get_student_profile_setup_options() from public, anon, authenticated;
revoke all on function public.complete_student_profile(text, uuid, smallint, text, uuid, text)
  from public, anon, authenticated;

grant execute on function public.get_student_profile_setup_options() to authenticated;
grant execute on function public.complete_student_profile(text, uuid, smallint, text, uuid, text)
  to authenticated;
