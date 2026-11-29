-- Migration: 20260924180000_admin_mass_provisioning_and_metadata.sql
-- Administrative mass provisioning for the MyGPM teacher/admin portal.

create extension if not exists "pgcrypto" with schema extensions;

create or replace function private.can_provision_students()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select auth.uid() is not null
    and exists (
      select 1
      from public.profiles
      where id = auth.uid()
        and role in ('teacher', 'admin')
    );
$$;

revoke all on function private.can_provision_students() from public;

create or replace function public.admin_get_provisioning_metadata()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_departments jsonb;
  v_classes jsonb;
  v_shifts jsonb;
  v_stats jsonb;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can provision accounts'
      using errcode = '42501';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', d.id, 'code', d.code, 'name', d.name
  ) order by d.code), '[]'::jsonb)
  into v_departments
  from public.departments d;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', c.id,
    'department_id', c.department_id,
    'name', c.name,
    'semester', c.semester,
    'academic_year', c.academic_year
  ) order by c.semester, c.name), '[]'::jsonb)
  into v_classes
  from public.classes c;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', s.id, 'class_id', s.class_id, 'name', s.name
  ) order by s.name), '[]'::jsonb)
  into v_shifts
  from public.shifts s;

  select jsonb_build_object(
    'total_students', (select count(*) from public.students),
    'total_departments', (select count(*) from public.departments),
    'total_classes', (select count(*) from public.classes),
    'active_sessions', (
      select count(*)
      from public.attendance_sessions
      where status = 'active'
    )
  ) into v_stats;

  return jsonb_build_object(
    'departments', v_departments,
    'classes', v_classes,
    'shifts', v_shifts,
    'stats', v_stats
  );
end;
$$;

create or replace function public.admin_mass_provision_students(
  p_prefix text,
  p_year text,
  p_dept_code text,
  p_start_roll integer,
  p_end_roll integer,
  p_class_id uuid,
  p_shift_id uuid,
  p_default_password text default '123456',
  p_domain text default 'mygpm.local'
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_dept_id uuid;
  v_class public.classes%rowtype;
  v_shift public.shifts%rowtype;
  v_roll text;
  v_enrollment text;
  v_email text;
  v_password text;
  v_user_id uuid;
  v_created_count integer := 0;
  v_existing_count integer := 0;
  v_results jsonb := '[]'::jsonb;
  v_status text;
  v_first_char text;
  i integer;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can provision accounts'
      using errcode = '42501';
  end if;

  if btrim(p_prefix) !~* '^[A-Z]{2}$' then
    raise exception 'Prefix must contain exactly two letters';
  end if;
  if btrim(p_year) !~ '^\d{2}$' then
    raise exception 'Admission year must contain exactly two digits';
  end if;
  if btrim(p_dept_code) !~* '^[A-Z]{2,4}$' then
    raise exception 'Department code is invalid';
  end if;
  if p_start_roll <= 0 or p_end_roll < p_start_roll then
    raise exception 'Invalid roll number range (% to %)', p_start_roll, p_end_roll;
  end if;
  if (p_end_roll - p_start_roll + 1) > 200 then
    raise exception 'Cannot provision more than 200 accounts in a single batch';
  end if;

  v_password := coalesce(nullif(btrim(p_default_password), ''), '123456');
  if length(v_password) < 6 then
    raise exception 'Default password must contain at least six characters';
  end if;

  select id into v_dept_id
  from public.departments
  where upper(code) = upper(btrim(p_dept_code));
  if v_dept_id is null then
    raise exception 'Department with code % not found', p_dept_code;
  end if;

  select * into v_class from public.classes where id = p_class_id;
  if v_class.id is null or v_class.department_id <> v_dept_id then
    raise exception 'Selected class does not belong to department %', p_dept_code;
  end if;

  select * into v_shift
  from public.shifts
  where id = p_shift_id and class_id = p_class_id;
  if v_shift.id is null then
    raise exception 'Selected shift does not belong to the selected class';
  end if;

  v_first_char := upper(left(btrim(p_prefix), 1));
  if v_first_char = 'F' and lower(v_shift.name) not like 'first%' then
    raise exception 'Prefixes beginning with F require First Shift';
  elsif v_first_char = 'S' and lower(v_shift.name) not like 'second%' then
    raise exception 'Prefixes beginning with S require Second Shift';
  end if;

  for i in p_start_roll..p_end_roll loop
    v_roll := lpad(i::text, 3, '0');
    v_enrollment := upper(btrim(p_prefix)) || btrim(p_year) || upper(btrim(p_dept_code)) || v_roll;
    v_email := lower(v_enrollment) || '@' || lower(btrim(p_domain));

    select id into v_user_id
    from auth.users
    where lower(email) = lower(v_email);

    if v_user_id is null then
      v_status := 'CREATED';
      v_user_id := extensions.gen_random_uuid();

      insert into auth.users (
        id, instance_id, aud, role, email, encrypted_password,
        email_confirmed_at, created_at, updated_at,
        raw_app_meta_data, raw_user_meta_data, is_super_admin
      ) values (
        v_user_id,
        '00000000-0000-0000-0000-000000000000',
        'authenticated',
        'authenticated',
        v_email,
        extensions.crypt(v_password, extensions.gen_salt('bf')),
        now(), now(), now(),
        '{"provider":"email","providers":["email"]}'::jsonb,
        jsonb_build_object(
          'full_name', 'Student ' || v_enrollment,
          'enrollment_number', v_enrollment
        ),
        false
      );

      insert into auth.identities (
        id, provider_id, user_id, identity_data,
        provider, last_sign_in_at, created_at, updated_at
      ) values (
        v_user_id,
        v_user_id::text,
        v_user_id,
        jsonb_build_object(
          'sub', v_user_id::text,
          'email', v_email,
          'email_verified', true,
          'phone_verified', false
        ),
        'email', now(), now(), now()
      );
      v_created_count := v_created_count + 1;
    else
      v_status := 'EXISTING';
      v_existing_count := v_existing_count + 1;
    end if;

    insert into public.profiles (
      id, role, full_name, enrollment_number, department_id,
      created_at, updated_at
    ) values (
      v_user_id,
      'student',
      'Student ' || v_enrollment,
      v_enrollment,
      v_dept_id,
      now(), now()
    )
    on conflict (id) do update
      set department_id = excluded.department_id,
          enrollment_number = excluded.enrollment_number,
          role = 'student',
          updated_at = now();

    insert into public.students (
      id, profile_id, class_id, shift_id, roll_number, status
    ) values (
      extensions.gen_random_uuid(),
      v_user_id,
      p_class_id,
      p_shift_id,
      v_roll,
      'active'
    )
    on conflict (profile_id) do update
      set class_id = excluded.class_id,
          shift_id = excluded.shift_id,
          roll_number = excluded.roll_number,
          status = 'active';

    v_results := v_results || jsonb_build_array(jsonb_build_object(
      'roll_number', v_roll,
      'enrollment_number', v_enrollment,
      'user_id', v_email,
      'default_password', v_password,
      'department', upper(btrim(p_dept_code)),
      'class_name', v_class.name,
      'semester', v_class.semester,
      'shift_name', v_shift.name,
      'status', v_status
    ));
  end loop;

  return jsonb_build_object(
    'success', true,
    'created_count', v_created_count,
    'existing_count', v_existing_count,
    'total_provisioned', v_created_count + v_existing_count,
    'students', v_results
  );
end;
$$;

create or replace function public.admin_list_students(
  p_department_id uuid default null,
  p_class_id uuid default null,
  p_shift_id uuid default null,
  p_search text default null
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_students jsonb;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can list student accounts'
      using errcode = '42501';
  end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'student_id', s.id,
    'profile_id', p.id,
    'full_name', p.full_name,
    'enrollment_number', p.enrollment_number,
    'user_id', u.email,
    'roll_number', s.roll_number,
    'status', s.status,
    'department_id', d.id,
    'department_code', d.code,
    'department_name', d.name,
    'class_id', c.id,
    'class_name', c.name,
    'semester', c.semester,
    'academic_year', c.academic_year,
    'shift_id', sh.id,
    'shift_name', sh.name
  ) order by c.semester, sh.name, s.roll_number), '[]'::jsonb)
  into v_students
  from public.students s
  join public.profiles p on p.id = s.profile_id
  left join auth.users u on u.id = p.id
  join public.classes c on c.id = s.class_id
  join public.departments d on d.id = c.department_id
  join public.shifts sh on sh.id = s.shift_id
  where (p_department_id is null or d.id = p_department_id)
    and (p_class_id is null or c.id = p_class_id)
    and (p_shift_id is null or sh.id = p_shift_id)
    and (
      p_search is null or btrim(p_search) = '' or
      p.enrollment_number ilike '%' || p_search || '%' or
      p.full_name ilike '%' || p_search || '%' or
      s.roll_number ilike '%' || p_search || '%'
    );

  return v_students;
end;
$$;

revoke all on function public.admin_get_provisioning_metadata() from public;
revoke all on function public.admin_mass_provision_students(text, text, text, integer, integer, uuid, uuid, text, text) from public;
revoke all on function public.admin_list_students(uuid, uuid, uuid, text) from public;

grant execute on function public.admin_get_provisioning_metadata() to authenticated;
grant execute on function public.admin_mass_provision_students(text, text, text, integer, integer, uuid, uuid, text, text) to authenticated;
grant execute on function public.admin_list_students(uuid, uuid, uuid, text) to authenticated;
