alter table public.profiles
  alter column full_name drop not null;

create function public.create_student_profile_after_auth_signup()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_enrollment_number text;
begin
  v_enrollment_number := new.raw_user_meta_data ->> 'enrollment_number';

  -- Auth users created for non-student roles do not carry student enrollment metadata.
  if v_enrollment_number is null then
    return new;
  end if;

  v_enrollment_number := upper(btrim(v_enrollment_number));
  if v_enrollment_number !~ '^[A-Z]{2}[0-9]{2}[A-Z]{2}[0-9]{3}$' then
    raise exception 'invalid student registration data'
      using errcode = '23514';
  end if;

  insert into public.profiles (
    id,
    role,
    full_name,
    enrollment_number,
    department_id
  ) values (
    new.id,
    'student',
    null,
    v_enrollment_number,
    null
  );

  return new;
exception
  when unique_violation then
    raise exception 'student registration could not be completed'
      using errcode = '23505';
end;
$$;

revoke all on function public.create_student_profile_after_auth_signup()
  from public, anon, authenticated;

create trigger create_student_profile_after_auth_signup
after insert on auth.users
for each row execute function public.create_student_profile_after_auth_signup();
