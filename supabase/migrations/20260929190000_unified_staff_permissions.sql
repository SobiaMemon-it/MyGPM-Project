-- Unify teacher and CR authorization while retaining profile role labels.
-- Both roles receive identical capabilities, limited to explicitly assigned
-- class, shift, subject, and optional practical-group scopes.

create table public.staff_assignments (
  id uuid primary key default gen_random_uuid(),
  profile_id uuid not null references public.profiles (id) on delete cascade,
  subject_id uuid not null references public.subjects (id) on delete restrict,
  class_id uuid not null references public.classes (id) on delete restrict,
  shift_id uuid not null,
  group_id uuid,
  created_at timestamptz not null default now(),
  constraint staff_assignments_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete restrict,
  constraint staff_assignments_group_scope_fkey foreign key (group_id, class_id, shift_id)
    references public.practical_groups (id, class_id, shift_id) on delete restrict,
  constraint staff_assignments_scope_key
    unique nulls not distinct (profile_id, subject_id, class_id, shift_id, group_id)
);

create function public.validate_staff_assignment_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_role text;
  v_profile_department_id uuid;
  v_subject_department_id uuid;
  v_class_department_id uuid;
begin
  select role, department_id
  into v_role, v_profile_department_id
  from public.profiles
  where id = new.profile_id;

  if v_role not in ('teacher', 'cr') then
    raise exception 'staff assignment requires a teacher or cr profile'
      using errcode = '23514';
  end if;

  select department_id into v_subject_department_id
  from public.subjects where id = new.subject_id;
  select department_id into v_class_department_id
  from public.classes where id = new.class_id;

  if v_profile_department_id is null
     or v_profile_department_id <> v_subject_department_id
     or v_profile_department_id <> v_class_department_id then
    raise exception 'staff assignment must remain inside the profile department'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_staff_assignment_scope() from public;

create trigger staff_assignment_scope_check
before insert or update of profile_id, subject_id, class_id, shift_id, group_id
on public.staff_assignments
for each row execute function public.validate_staff_assignment_scope();

insert into public.staff_assignments (
  profile_id, subject_id, class_id, shift_id, group_id, created_at
)
select teacher.profile_id, assignment.subject_id, assignment.class_id,
       assignment.shift_id, assignment.group_id, assignment.created_at
from public.teacher_assignments assignment
join public.teachers teacher on teacher.id = assignment.teacher_id
on conflict (profile_id, subject_id, class_id, shift_id, group_id) do nothing;

insert into public.staff_assignments (
  profile_id, subject_id, class_id, shift_id, group_id, created_at
)
select student.profile_id, permission.subject_id, permission.class_id,
       permission.shift_id, null, permission.created_at
from public.cr_permissions permission
join public.students student on student.id = permission.cr_id
where permission.subject_id is not null
  and permission.revoked_at is null
  and permission.expires_at > statement_timestamp()
on conflict (profile_id, subject_id, class_id, shift_id, group_id) do nothing;

alter table public.staff_assignments enable row level security;
grant select on public.staff_assignments to authenticated;

create policy staff_assignments_select_authorized
on public.staff_assignments for select to authenticated
using (private.is_admin() or profile_id = auth.uid());

create or replace function private.is_staff()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select auth.uid() is not null
    and exists (
      select 1 from public.profiles
      where id = auth.uid() and role in ('teacher', 'cr')
    );
$$;

create or replace function private.staff_has_any_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.staff_assignments assignment
    where assignment.profile_id = auth.uid()
      and (p_class_id is null or assignment.class_id = p_class_id)
      and (p_shift_id is null or assignment.shift_id = p_shift_id)
      and (p_subject_id is null or assignment.subject_id = p_subject_id)
  );
$$;

create or replace function private.staff_has_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid,
  p_group_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from public.staff_assignments assignment
    where assignment.profile_id = auth.uid()
      and assignment.class_id = p_class_id
      and assignment.shift_id = p_shift_id
      and (p_subject_id is null or assignment.subject_id = p_subject_id)
      and (
        (p_group_id is null and assignment.group_id is null)
        or (p_group_id is not null and (
          assignment.group_id is null or assignment.group_id = p_group_id
        ))
      )
  );
$$;

-- Keep old function names as compatibility wrappers for existing policies/RPCs.
create or replace function private.has_active_cr_permission(
  p_permission text,
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.staff_has_any_assignment(p_class_id, p_shift_id, p_subject_id);
$$;

create or replace function private.teacher_has_any_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.staff_has_any_assignment(p_class_id, p_shift_id, p_subject_id);
$$;

create or replace function private.can_access_subject(p_subject_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or private.staff_has_any_assignment(null, null, p_subject_id)
    or private.teacher_has_any_assignment(null, null, p_subject_id)
    or exists (
      select 1
      from public.students as student
      where student.profile_id = auth.uid()
        and (
          exists (
            select 1 from public.subject_offerings as so
            where so.class_id = student.class_id
              and so.shift_id = student.shift_id
              and so.subject_id = p_subject_id
              and so.is_active = true
          )
          or exists (
            select 1 from public.teacher_assignments as assignment
            where assignment.class_id = student.class_id
              and assignment.shift_id = student.shift_id
              and assignment.subject_id = p_subject_id
          )
          or exists (
            select 1 from public.timetable as tt
            where tt.class_id = student.class_id
              and tt.shift_id = student.shift_id
              and tt.subject_id = p_subject_id
          )
        )
    );
$$;

create or replace function private.teacher_has_assignment(
  p_class_id uuid,
  p_shift_id uuid,
  p_subject_id uuid,
  p_group_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.staff_has_assignment(p_class_id, p_shift_id, p_subject_id, p_group_id);
$$;

create or replace function private.can_publish_offering(p_offering_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1
      from public.subject_offerings offering
      where offering.id = p_offering_id
        and private.staff_has_assignment(
          offering.class_id, offering.shift_id, offering.subject_id, offering.group_id
        )
    );
$$;

create or replace function private.can_publish_notice(p_notice_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1 from public.notices notice
      where notice.id = p_notice_id
        and notice.target_class_id is not null
        and notice.target_shift_id is not null
        and private.staff_has_any_assignment(
          notice.target_class_id, notice.target_shift_id, null
        )
    );
$$;

create or replace function private.can_update_curriculum_progress(p_curriculum_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1
      from public.curriculum curriculum
      join public.subject_offerings offering
        on offering.id = curriculum.subject_offering_id
      where curriculum.id = p_curriculum_id
        and private.staff_has_assignment(
          offering.class_id, offering.shift_id, offering.subject_id, offering.group_id
        )
    );
$$;

-- Replace role-specific publishing checks with the same assigned-scope check.
drop policy if exists notices_publish_authorized on public.notices;
create policy notices_publish_authorized
on public.notices for all to authenticated
using (private.can_publish_notice(id))
with check (
  private.is_admin()
  or (
    target_class_id is not null
    and target_shift_id is not null
    and private.staff_has_any_assignment(target_class_id, target_shift_id, null)
  )
);
