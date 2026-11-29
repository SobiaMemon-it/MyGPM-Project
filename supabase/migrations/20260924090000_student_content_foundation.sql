-- Phase A: Student content foundation
-- Heavy files remain in Google Drive. Supabase stores scoped metadata and Drive viewer URLs only.

create table public.subject_offerings (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects(id) on delete restrict,
  class_id uuid not null references public.classes(id) on delete restrict,
  shift_id uuid not null,
  group_id uuid,
  teacher_id uuid references public.teachers(id) on delete set null,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint subject_offerings_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts(id, class_id) on delete restrict,
  constraint subject_offerings_group_scope_fkey foreign key (group_id, class_id, shift_id)
    references public.practical_groups(id, class_id, shift_id) on delete restrict,
  constraint subject_offerings_scope_key unique nulls not distinct (subject_id, class_id, shift_id, group_id)
);

create index subject_offerings_student_scope_idx
  on public.subject_offerings(class_id, shift_id, group_id) where is_active;

alter table public.resources
  add column subject_offering_id uuid references public.subject_offerings(id) on delete restrict,
  add column drive_url text,
  add column description text,
  add column is_pinned boolean not null default false,
  add column published_at timestamptz,
  add column archived_at timestamptz,
  add column updated_at timestamptz not null default now();

alter table public.assignments
  add column subject_offering_id uuid references public.subject_offerings(id) on delete restrict,
  add column drive_url text,
  add column published_at timestamptz,
  add column archived_at timestamptz,
  add column updated_at timestamptz not null default now();

alter table public.previous_papers
  add column subject_offering_id uuid references public.subject_offerings(id) on delete restrict,
  add column title text,
  add column drive_url text,
  add column archived_at timestamptz,
  add column updated_at timestamptz not null default now();

alter table public.curriculum
  add column subject_offering_id uuid references public.subject_offerings(id) on delete restrict,
  add column unit_name text,
  add column archived_at timestamptz,
  add column updated_at timestamptz not null default now();

alter table public.notices
  add column target_department_id uuid references public.departments(id) on delete cascade,
  add column target_group_id uuid,
  add column target_semester smallint,
  add column category text not null default 'general',
  add column priority text not null default 'normal',
  add column drive_url text,
  add column published_at timestamptz not null default now(),
  add column updated_at timestamptz not null default now(),
  add column archived_at timestamptz,
  add constraint notices_target_group_scope_fkey foreign key (target_group_id, target_class_id, target_shift_id)
    references public.practical_groups(id, class_id, shift_id) on delete cascade,
  add constraint notices_target_semester_positive check (target_semester is null or target_semester > 0),
  add constraint notices_category_not_blank check (btrim(category) <> ''),
  add constraint notices_priority_check check (priority in ('normal', 'important', 'urgent')),
  add constraint notices_group_requires_class_shift check (
    target_group_id is null or (target_class_id is not null and target_shift_id is not null)
  );

create table public.student_notice_status (
  notice_id uuid not null references public.notices(id) on delete cascade,
  student_id uuid not null references public.students(id) on delete cascade,
  read_at timestamptz,
  acknowledged_at timestamptz,
  primary key (notice_id, student_id)
);

create index student_notice_status_student_unread_idx
  on public.student_notice_status(student_id, notice_id) where read_at is null;

create table public.curriculum_topic_progress (
  curriculum_id uuid primary key references public.curriculum(id) on delete cascade,
  status text not null default 'not_started',
  updated_by uuid not null references public.profiles(id) on delete restrict,
  updated_at timestamptz not null default now(),
  constraint curriculum_topic_progress_status_check check (status in ('not_started', 'in_progress', 'completed'))
);

create table public.college_links (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  subtitle text,
  url text not null,
  icon_key text not null,
  display_order integer not null,
  audience_role text,
  department_id uuid references public.departments(id) on delete cascade,
  is_active boolean not null default true,
  created_by uuid not null references public.profiles(id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint college_links_title_not_blank check (btrim(title) <> ''),
  constraint college_links_url_https check (url ~ '^https://'),
  constraint college_links_icon_key_not_blank check (btrim(icon_key) <> ''),
  constraint college_links_display_order_nonnegative check (display_order >= 0),
  constraint college_links_role_check check (audience_role is null or audience_role in ('student', 'teacher', 'cr', 'admin'))
);

create unique index college_links_display_order_active_idx
  on public.college_links(department_id, audience_role, display_order) where is_active;

alter table public.notifications
  add column entity_type text,
  add column entity_id uuid,
  add column deep_link_route text,
  add column priority text not null default 'normal',
  add column read_at timestamptz,
  add constraint notifications_priority_check check (priority in ('normal', 'important', 'urgent'));

create table public.device_push_tokens (
  id uuid primary key default gen_random_uuid(),
  profile_id uuid not null references public.profiles(id) on delete cascade,
  platform text not null,
  token text not null,
  device_id text,
  last_seen_at timestamptz not null default now(),
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  constraint device_push_tokens_platform_check check (platform in ('android', 'ios')),
  constraint device_push_tokens_token_not_blank check (btrim(token) <> ''),
  constraint device_push_tokens_token_key unique (token)
);

create index device_push_tokens_profile_active_idx
  on public.device_push_tokens(profile_id, last_seen_at desc) where revoked_at is null;

create or replace function public.is_valid_google_drive_viewer_url(p_url text)
returns boolean
language sql
immutable
set search_path = ''
as $$
  select p_url is not null
    and btrim(p_url) ~ '^https://(drive\.google\.com|docs\.google\.com)/';
$$;

alter table public.resources
  add constraint resources_drive_url_check check (drive_url is null or public.is_valid_google_drive_viewer_url(drive_url));
alter table public.assignments
  add constraint assignments_drive_url_check check (drive_url is null or public.is_valid_google_drive_viewer_url(drive_url));
alter table public.previous_papers
  add constraint previous_papers_drive_url_check check (drive_url is null or public.is_valid_google_drive_viewer_url(drive_url));
alter table public.notices
  add constraint notices_drive_url_check check (drive_url is null or public.is_valid_google_drive_viewer_url(drive_url));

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
        and (
          (offering.teacher_id is not null and offering.teacher_id = private.current_teacher_id())
          or exists (
            select 1
            from public.students student
            join public.profiles profile on profile.id = student.profile_id
            where student.profile_id = auth.uid()
              and profile.role = 'cr'
              and student.class_id = offering.class_id
              and student.shift_id = offering.shift_id
          )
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
      select 1
      from public.notices notice
      join public.students student on student.profile_id = auth.uid()
      join public.profiles profile on profile.id = student.profile_id
      where notice.id = p_notice_id
        and profile.role = 'cr'
        and notice.target_class_id = student.class_id
        and notice.target_shift_id = student.shift_id
    )
    or exists (
      select 1
      from public.notices notice
      join public.teacher_assignments assignment
        on assignment.class_id = notice.target_class_id
       and assignment.shift_id = notice.target_shift_id
      join public.teachers teacher on teacher.id = assignment.teacher_id
      where notice.id = p_notice_id
        and teacher.profile_id = auth.uid()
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
      join public.subject_offerings offering on offering.id = curriculum.subject_offering_id
      where curriculum.id = p_curriculum_id
        and (
          (offering.teacher_id is not null and offering.teacher_id = private.current_teacher_id())
          or private.has_active_cr_permission(
            'UPDATE_CURRICULUM_PROGRESS', offering.class_id, offering.shift_id, offering.subject_id
          )
        )
    );
$$;

create or replace function private.can_read_notice_v2(p_notice_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.notices notice
    where notice.id = p_notice_id
      and notice.archived_at is null
      and auth.uid() is not null
      and (
        private.is_admin()
        or exists (
          select 1
          from public.students student
          join public.classes class on class.id = student.class_id
          where student.profile_id = auth.uid()
            and (notice.target_department_id is null or class.department_id = notice.target_department_id)
            and (notice.target_class_id is null or student.class_id = notice.target_class_id)
            and (notice.target_shift_id is null or student.shift_id = notice.target_shift_id)
            and (notice.target_group_id is null or exists (
              select 1 from public.student_group_members membership
              where membership.student_id = student.id and membership.group_id = notice.target_group_id
            ))
            and (notice.target_semester is null or class.semester = notice.target_semester)
        )
        or exists (
          select 1 from public.teachers teacher
          where teacher.profile_id = auth.uid()
            and (notice.target_department_id is null or teacher.department_id = notice.target_department_id)
        )
      )
  );
$$;

alter table public.subject_offerings enable row level security;
alter table public.student_notice_status enable row level security;
alter table public.curriculum_topic_progress enable row level security;
alter table public.college_links enable row level security;
alter table public.device_push_tokens enable row level security;

grant select on public.subject_offerings, public.student_notice_status,
  public.curriculum_topic_progress, public.college_links, public.device_push_tokens
  to authenticated;
grant insert, update, delete on public.student_notice_status, public.curriculum_topic_progress,
  public.device_push_tokens to authenticated;
grant insert, update, delete on public.resources, public.assignments, public.previous_papers,
  public.notices to authenticated;

drop policy if exists notices_select_authorized on public.notices;
drop policy if exists resources_select_authorized on public.resources;
drop policy if exists assignments_select_authorized on public.assignments;
drop policy if exists previous_papers_select_authorized on public.previous_papers;
create policy notices_select_authorized_v2 on public.notices for select to authenticated
  using (private.can_read_notice_v2(id));

create policy notices_publish_authorized on public.notices for all to authenticated
  using (private.can_publish_notice(id))
  with check (
    private.is_admin()
    or (
      target_class_id is not null
      and target_shift_id is not null
      and exists (
        select 1 from public.students student
        join public.profiles profile on profile.id = student.profile_id
        where student.profile_id = auth.uid()
          and profile.role = 'cr'
          and student.class_id = target_class_id
          and student.shift_id = target_shift_id
      )
    )
    or exists (
      select 1 from public.teacher_assignments assignment
      join public.teachers teacher on teacher.id = assignment.teacher_id
      where teacher.profile_id = auth.uid()
        and assignment.class_id = target_class_id
        and assignment.shift_id = target_shift_id
    )
  );

create policy subject_offerings_select_authorized on public.subject_offerings for select to authenticated
  using (private.can_access_academic_scope(class_id, shift_id, subject_id, group_id));

create policy resources_select_authorized_v2 on public.resources for select to authenticated
  using (archived_at is null and subject_offering_id is not null and private.can_access_academic_scope(
    (select class_id from public.subject_offerings where id = subject_offering_id),
    (select shift_id from public.subject_offerings where id = subject_offering_id),
    (select subject_id from public.subject_offerings where id = subject_offering_id),
    (select group_id from public.subject_offerings where id = subject_offering_id)
  ));

create policy assignments_select_authorized_v2 on public.assignments for select to authenticated
  using (archived_at is null and subject_offering_id is not null and private.can_access_academic_scope(
    (select class_id from public.subject_offerings where id = subject_offering_id),
    (select shift_id from public.subject_offerings where id = subject_offering_id),
    (select subject_id from public.subject_offerings where id = subject_offering_id),
    (select group_id from public.subject_offerings where id = subject_offering_id)
  ));

create policy resources_publish_authorized on public.resources for all to authenticated
  using (private.can_publish_offering(subject_offering_id))
  with check (private.can_publish_offering(subject_offering_id));
create policy assignments_publish_authorized on public.assignments for all to authenticated
  using (private.can_publish_offering(subject_offering_id))
  with check (private.can_publish_offering(subject_offering_id));
create policy previous_papers_publish_authorized on public.previous_papers for all to authenticated
  using (private.can_publish_offering(subject_offering_id))
  with check (private.can_publish_offering(subject_offering_id));

create policy curriculum_topic_progress_select_authorized on public.curriculum_topic_progress for select to authenticated
  using (exists (
    select 1 from public.curriculum curriculum
    join public.subject_offerings offering on offering.id = curriculum.subject_offering_id
    where curriculum.id = curriculum_topic_progress.curriculum_id
      and private.can_access_academic_scope(offering.class_id, offering.shift_id, offering.subject_id, offering.group_id)
  ));
create policy curriculum_topic_progress_update_authorized on public.curriculum_topic_progress for all to authenticated
  using (private.can_update_curriculum_progress(curriculum_id))
  with check (private.can_update_curriculum_progress(curriculum_id));

create policy college_links_select_authorized on public.college_links for select to authenticated
  using (is_active and (audience_role is null or audience_role = (select role from public.profiles where id = auth.uid())));
create policy college_links_admin_write on public.college_links for all to authenticated
  using (private.is_admin()) with check (private.is_admin());

create policy student_notice_status_select_own on public.student_notice_status for select to authenticated
  using (student_id = private.current_student_id());
create policy student_notice_status_update_own on public.student_notice_status for insert to authenticated
  with check (student_id = private.current_student_id());
create policy student_notice_status_update_existing_own on public.student_notice_status for update to authenticated
  using (student_id = private.current_student_id()) with check (student_id = private.current_student_id());

create policy device_push_tokens_own on public.device_push_tokens for all to authenticated
  using (profile_id = auth.uid()) with check (profile_id = auth.uid());

revoke all on function public.is_valid_google_drive_viewer_url(text) from public, anon, authenticated;
revoke all on function private.can_publish_offering(uuid) from public, anon, authenticated;
revoke all on function private.can_publish_notice(uuid) from public, anon, authenticated;
revoke all on function private.can_update_curriculum_progress(uuid) from public, anon, authenticated;
revoke all on function private.can_read_notice_v2(uuid) from public, anon, authenticated;
grant execute on function private.can_publish_offering(uuid), private.can_publish_notice(uuid),
  private.can_update_curriculum_progress(uuid), private.can_read_notice_v2(uuid) to authenticated;

notify pgrst, 'reload schema';
