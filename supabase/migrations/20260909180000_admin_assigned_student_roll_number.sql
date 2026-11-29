alter table public.students
  alter column roll_number drop not null;

comment on column public.students.roll_number is
  'Administratively assigned roll number. NULL means assignment is pending; assigned values remain nonblank and unique within a shift.';

drop function if exists public.complete_student_profile(text, uuid, smallint, text, uuid, text);

create or replace function public.complete_student_profile(
  p_full_name text,
  p_department_id uuid,
  p_semester smallint,
  p_academic_year text,
  p_shift_id uuid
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
     or p_academic_year is null or btrim(p_academic_year) = '' then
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

  insert into public.students (profile_id, class_id, shift_id)
  values (auth.uid(), v_class_id, p_shift_id)
  returning * into v_student;

  return v_student;
end;
$$;

revoke all on function public.complete_student_profile(text, uuid, smallint, text, uuid)
  from public, anon, authenticated;

grant execute on function public.complete_student_profile(text, uuid, smallint, text, uuid)
  to authenticated;
