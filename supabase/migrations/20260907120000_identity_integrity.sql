create function public.validate_student_profile_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_role text;
  v_profile_department_id uuid;
  v_class_department_id uuid;
begin
  select role, department_id
  into v_role, v_profile_department_id
  from public.profiles
  where id = new.profile_id;

  if v_role not in ('student', 'cr') then
    raise exception 'student entity requires a student or cr profile'
      using errcode = '23514';
  end if;

  select department_id
  into v_class_department_id
  from public.classes
  where id = new.class_id;

  if v_profile_department_id is null
     or v_profile_department_id <> v_class_department_id then
    raise exception 'student profile department must match the student class department'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_student_profile_scope() from public;

create trigger student_profile_scope_check
before insert or update of profile_id, class_id
on public.students
for each row execute function public.validate_student_profile_scope();

create function public.validate_teacher_profile_role()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.profiles
    where id = new.profile_id
      and role = 'teacher'
  ) then
    raise exception 'teacher entity requires a teacher profile'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_teacher_profile_role() from public;

create trigger teacher_profile_role_check
before insert or update of profile_id
on public.teachers
for each row execute function public.validate_teacher_profile_role();

create function public.validate_cr_permission_role()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.students as student
    join public.profiles as profile on profile.id = student.profile_id
    where student.id = new.cr_id
      and profile.role = 'cr'
  ) then
    raise exception 'CR permission requires a student entity with a cr profile'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_cr_permission_role() from public;

create trigger cr_permission_role_check
before insert or update of cr_id
on public.cr_permissions
for each row execute function public.validate_cr_permission_role();

create function public.protect_profile_entity_consistency()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if exists (
    select 1
    from public.students as student
    join public.classes as class on class.id = student.class_id
    where student.profile_id = old.id
      and (
        new.role not in ('student', 'cr')
        or new.department_id is null
        or new.department_id <> class.department_id
      )
  ) then
    raise exception 'profile update conflicts with its student entity'
      using errcode = '23514';
  end if;

  if exists (
    select 1
    from public.teachers as teacher
    where teacher.profile_id = old.id
      and (
        new.role <> 'teacher'
        or new.department_id is null
        or new.department_id <> teacher.department_id
      )
  ) then
    raise exception 'profile update conflicts with its teacher entity'
      using errcode = '23514';
  end if;

  if old.role = 'cr'
     and new.role <> 'cr'
     and exists (
       select 1
       from public.students as student
       join public.cr_permissions as permission on permission.cr_id = student.id
       where student.profile_id = old.id
         and permission.revoked_at is null
     ) then
    raise exception 'cannot remove cr role while active CR permissions exist'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.protect_profile_entity_consistency() from public;

create trigger profile_entity_consistency_check
before update of role, department_id
on public.profiles
for each row execute function public.protect_profile_entity_consistency();
