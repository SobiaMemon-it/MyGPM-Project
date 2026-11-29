create table public.departments (
  id uuid primary key default gen_random_uuid(),
  code text not null,
  name text not null,
  created_at timestamptz not null default now(),
  constraint departments_code_not_blank check (btrim(code) <> ''),
  constraint departments_name_not_blank check (btrim(name) <> ''),
  constraint departments_code_key unique (code),
  constraint departments_name_key unique (name)
);

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  role text not null,
  full_name text not null,
  enrollment_number text,
  department_id uuid references public.departments (id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint profiles_role_check check (role in ('student', 'teacher', 'cr', 'admin')),
  constraint profiles_full_name_not_blank check (btrim(full_name) <> ''),
  constraint profiles_enrollment_number_not_blank check (
    enrollment_number is null or btrim(enrollment_number) <> ''
  ),
  constraint profiles_student_enrollment_required check (
    role not in ('student', 'cr') or enrollment_number is not null
  ),
  constraint profiles_enrollment_number_key unique (enrollment_number),
  constraint profiles_id_department_key unique (id, department_id)
);

create table public.classes (
  id uuid primary key default gen_random_uuid(),
  department_id uuid not null references public.departments (id) on delete restrict,
  name text not null,
  semester smallint not null,
  academic_year text not null,
  created_at timestamptz not null default now(),
  constraint classes_name_not_blank check (btrim(name) <> ''),
  constraint classes_semester_positive check (semester > 0),
  constraint classes_academic_year_not_blank check (btrim(academic_year) <> ''),
  constraint classes_scope_key unique (department_id, name, semester, academic_year),
  constraint classes_id_department_key unique (id, department_id)
);

create table public.shifts (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes (id) on delete cascade,
  name text not null,
  created_at timestamptz not null default now(),
  constraint shifts_name_not_blank check (btrim(name) <> ''),
  constraint shifts_class_name_key unique (class_id, name),
  constraint shifts_id_class_key unique (id, class_id)
);

create table public.students (
  id uuid primary key default gen_random_uuid(),
  profile_id uuid not null references public.profiles (id) on delete restrict,
  class_id uuid not null references public.classes (id) on delete restrict,
  shift_id uuid not null,
  roll_number text not null,
  status text not null default 'active',
  constraint students_profile_key unique (profile_id),
  constraint students_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete restrict,
  constraint students_roll_number_not_blank check (btrim(roll_number) <> ''),
  constraint students_status_not_blank check (btrim(status) <> ''),
  constraint students_shift_roll_number_key unique (shift_id, roll_number),
  constraint students_id_scope_key unique (id, class_id, shift_id)
);

create table public.teachers (
  id uuid primary key default gen_random_uuid(),
  profile_id uuid not null,
  department_id uuid not null references public.departments (id) on delete restrict,
  constraint teachers_profile_department_fkey foreign key (profile_id, department_id)
    references public.profiles (id, department_id) on delete restrict,
  constraint teachers_profile_key unique (profile_id)
);

create table public.subjects (
  id uuid primary key default gen_random_uuid(),
  department_id uuid not null references public.departments (id) on delete restrict,
  code text not null,
  name text not null,
  is_practical boolean not null default false,
  constraint subjects_code_not_blank check (btrim(code) <> ''),
  constraint subjects_name_not_blank check (btrim(name) <> ''),
  constraint subjects_department_code_key unique (department_id, code)
);

create table public.practical_groups (
  id uuid primary key default gen_random_uuid(),
  class_id uuid not null references public.classes (id) on delete cascade,
  shift_id uuid not null,
  name text not null,
  constraint practical_groups_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete cascade,
  constraint practical_groups_name_not_blank check (btrim(name) <> ''),
  constraint practical_groups_shift_name_key unique (shift_id, name),
  constraint practical_groups_id_scope_key unique (id, class_id, shift_id)
);

create table public.student_group_members (
  group_id uuid not null,
  student_id uuid not null,
  class_id uuid not null,
  shift_id uuid not null,
  constraint student_group_members_pkey primary key (group_id, student_id),
  constraint student_group_members_group_scope_fkey
    foreign key (group_id, class_id, shift_id)
    references public.practical_groups (id, class_id, shift_id) on delete cascade,
  constraint student_group_members_student_scope_fkey
    foreign key (student_id, class_id, shift_id)
    references public.students (id, class_id, shift_id) on delete cascade
);

create table public.teacher_assignments (
  id uuid primary key default gen_random_uuid(),
  teacher_id uuid not null references public.teachers (id) on delete restrict,
  subject_id uuid not null references public.subjects (id) on delete restrict,
  class_id uuid not null references public.classes (id) on delete restrict,
  shift_id uuid not null,
  group_id uuid,
  created_at timestamptz not null default now(),
  constraint teacher_assignments_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete restrict,
  constraint teacher_assignments_group_scope_fkey foreign key (group_id, class_id, shift_id)
    references public.practical_groups (id, class_id, shift_id) on delete restrict,
  constraint teacher_assignments_scope_key
    unique nulls not distinct (teacher_id, subject_id, class_id, shift_id, group_id)
);

create function public.validate_teacher_assignment_department_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.teachers as teacher
    join public.subjects as subject
      on subject.id = new.subject_id
     and subject.department_id = teacher.department_id
    join public.classes as class
      on class.id = new.class_id
     and class.department_id = teacher.department_id
    where teacher.id = new.teacher_id
  ) then
    raise exception 'teacher, subject, and class must belong to the same department'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_teacher_assignment_department_scope() from public;

create trigger teacher_assignment_department_scope_check
before insert or update of teacher_id, subject_id, class_id
on public.teacher_assignments
for each row execute function public.validate_teacher_assignment_department_scope();

create table public.timetable (
  id uuid primary key default gen_random_uuid(),
  teacher_assignment_id uuid not null
    references public.teacher_assignments (id) on delete cascade,
  class_id uuid not null references public.classes (id) on delete restrict,
  shift_id uuid not null,
  subject_id uuid not null references public.subjects (id) on delete restrict,
  teacher_id uuid not null references public.teachers (id) on delete restrict,
  group_id uuid,
  entry_type text not null,
  day_of_week smallint not null,
  start_time time not null,
  end_time time not null,
  room text,
  constraint timetable_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete restrict,
  constraint timetable_group_scope_fkey foreign key (group_id, class_id, shift_id)
    references public.practical_groups (id, class_id, shift_id) on delete restrict,
  constraint timetable_entry_type_check check (entry_type in ('lecture', 'practical')),
  constraint timetable_group_type_check check (group_id is null or entry_type = 'practical'),
  constraint timetable_day_of_week_check check (day_of_week between 1 and 7),
  constraint timetable_time_range_check check (end_time > start_time),
  constraint timetable_room_not_blank check (room is null or btrim(room) <> '')
);

create function public.validate_timetable_assignment_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.teacher_assignments as assignment
    where assignment.id = new.teacher_assignment_id
      and assignment.teacher_id = new.teacher_id
      and assignment.subject_id = new.subject_id
      and assignment.class_id = new.class_id
      and assignment.shift_id = new.shift_id
      and assignment.group_id is not distinct from new.group_id
  ) then
    raise exception 'timetable scope must match its teacher assignment'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_timetable_assignment_scope() from public;

create trigger timetable_assignment_scope_check
before insert or update of teacher_assignment_id, teacher_id, subject_id, class_id, shift_id, group_id
on public.timetable
for each row execute function public.validate_timetable_assignment_scope();

create function public.prevent_referenced_assignment_scope_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if row(old.teacher_id, old.subject_id, old.class_id, old.shift_id, old.group_id)
      is distinct from
     row(new.teacher_id, new.subject_id, new.class_id, new.shift_id, new.group_id)
     and exists (
       select 1
       from public.timetable
       where teacher_assignment_id = old.id
     ) then
    raise exception 'teacher assignment scope cannot change while timetable entries reference it'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.prevent_referenced_assignment_scope_change() from public;

create trigger referenced_teacher_assignment_scope_immutable
before update of teacher_id, subject_id, class_id, shift_id, group_id
on public.teacher_assignments
for each row execute function public.prevent_referenced_assignment_scope_change();

create table public.attendance_sessions (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects (id) on delete restrict,
  class_id uuid not null references public.classes (id) on delete restrict,
  shift_id uuid not null,
  group_id uuid,
  timetable_id uuid references public.timetable (id) on delete restrict,
  created_by uuid not null references public.profiles (id) on delete restrict,
  started_at timestamptz not null default now(),
  expires_at timestamptz not null,
  ended_at timestamptz,
  status text not null default 'active',
  latitude double precision,
  longitude double precision,
  radius_meters double precision,
  created_at timestamptz not null default now(),
  constraint attendance_sessions_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete restrict,
  constraint attendance_sessions_group_scope_fkey foreign key (group_id, class_id, shift_id)
    references public.practical_groups (id, class_id, shift_id) on delete restrict,
  constraint attendance_sessions_window_check check (expires_at > started_at),
  constraint attendance_sessions_ended_at_check check (
    ended_at is null or ended_at >= started_at
  ),
  constraint attendance_sessions_status_check
    check (status in ('active', 'closed', 'expired', 'cancelled')),
  constraint attendance_sessions_geofence_complete_check check (
    (latitude is null and longitude is null and radius_meters is null)
    or
    (latitude is not null and longitude is not null and radius_meters is not null)
  ),
  constraint attendance_sessions_latitude_check check (
    latitude is null or latitude between -90 and 90
  ),
  constraint attendance_sessions_longitude_check check (
    longitude is null or longitude between -180 and 180
  ),
  constraint attendance_sessions_radius_check check (
    radius_meters is null or radius_meters > 0
  )
);

create function public.validate_attendance_session_department_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.subjects as subject
    join public.classes as class
      on class.id = new.class_id
     and class.department_id = subject.department_id
    where subject.id = new.subject_id
  ) then
    raise exception 'attendance subject and class must belong to the same department'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_attendance_session_department_scope() from public;

create trigger attendance_session_department_scope_check
before insert or update of subject_id, class_id
on public.attendance_sessions
for each row execute function public.validate_attendance_session_department_scope();

create function public.validate_attendance_timetable_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if new.timetable_id is not null and not exists (
    select 1
    from public.timetable as entry
    where entry.id = new.timetable_id
      and entry.subject_id = new.subject_id
      and entry.class_id = new.class_id
      and entry.shift_id = new.shift_id
      and entry.group_id is not distinct from new.group_id
  ) then
    raise exception 'attendance session scope must match its timetable entry'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_attendance_timetable_scope() from public;

create trigger attendance_timetable_scope_check
before insert or update of timetable_id, subject_id, class_id, shift_id, group_id
on public.attendance_sessions
for each row execute function public.validate_attendance_timetable_scope();

create function public.prevent_referenced_timetable_scope_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if row(
       old.teacher_assignment_id,
       old.teacher_id,
       old.subject_id,
       old.class_id,
       old.shift_id,
       old.group_id
     ) is distinct from row(
       new.teacher_assignment_id,
       new.teacher_id,
       new.subject_id,
       new.class_id,
       new.shift_id,
       new.group_id
     ) and exists (
       select 1
       from public.attendance_sessions
       where timetable_id = old.id
     ) then
    raise exception 'timetable scope cannot change while attendance sessions reference it'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.prevent_referenced_timetable_scope_change() from public;

create trigger referenced_timetable_scope_immutable
before update of teacher_assignment_id, teacher_id, subject_id, class_id, shift_id, group_id
on public.timetable
for each row execute function public.prevent_referenced_timetable_scope_change();

create table public.attendance_records (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references public.attendance_sessions (id) on delete cascade,
  student_id uuid not null references public.students (id) on delete restrict,
  status text not null,
  marked_at timestamptz not null default now(),
  client_timestamp timestamptz not null,
  latitude double precision,
  longitude double precision,
  accuracy_meters double precision,
  corrected_by uuid references public.profiles (id) on delete restrict,
  corrected_at timestamptz,
  constraint attendance_records_session_student_key unique (session_id, student_id),
  constraint attendance_records_status_not_blank check (btrim(status) <> ''),
  constraint attendance_records_location_pair_check check (
    (latitude is null) = (longitude is null)
  ),
  constraint attendance_records_latitude_check check (
    latitude is null or latitude between -90 and 90
  ),
  constraint attendance_records_longitude_check check (
    longitude is null or longitude between -180 and 180
  ),
  constraint attendance_records_accuracy_check check (
    accuracy_meters is null or accuracy_meters >= 0
  ),
  constraint attendance_records_correction_pair_check check (
    (corrected_by is null) = (corrected_at is null)
  )
);

create function public.validate_attendance_record_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.attendance_sessions as session
    join public.students as student
      on student.id = new.student_id
     and student.class_id = session.class_id
     and student.shift_id = session.shift_id
    where session.id = new.session_id
      and (
        session.group_id is null
        or exists (
          select 1
          from public.student_group_members as membership
          where membership.group_id = session.group_id
            and membership.student_id = student.id
            and membership.class_id = session.class_id
            and membership.shift_id = session.shift_id
        )
      )
  ) then
    raise exception 'student does not belong to the attendance session scope'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.validate_attendance_record_scope() from public;

create trigger attendance_record_scope_check
before insert or update of session_id, student_id
on public.attendance_records
for each row execute function public.validate_attendance_record_scope();

create function public.prevent_recorded_session_scope_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if row(old.subject_id, old.class_id, old.shift_id, old.group_id, old.timetable_id)
      is distinct from
     row(new.subject_id, new.class_id, new.shift_id, new.group_id, new.timetable_id)
     and exists (
       select 1
       from public.attendance_records
       where session_id = old.id
     ) then
    raise exception 'attendance session scope cannot change after attendance is recorded'
      using errcode = '23514';
  end if;

  return new;
end;
$$;

revoke all on function public.prevent_recorded_session_scope_change() from public;

create trigger recorded_attendance_session_scope_immutable
before update of subject_id, class_id, shift_id, group_id, timetable_id
on public.attendance_sessions
for each row execute function public.prevent_recorded_session_scope_change();

create table public.cr_permissions (
  id uuid primary key default gen_random_uuid(),
  teacher_id uuid not null references public.teachers (id) on delete restrict,
  cr_id uuid not null references public.students (id) on delete restrict,
  permission text not null,
  class_id uuid not null references public.classes (id) on delete cascade,
  shift_id uuid not null,
  subject_id uuid references public.subjects (id) on delete cascade,
  expires_at timestamptz not null,
  created_at timestamptz not null default now(),
  revoked_at timestamptz,
  constraint cr_permissions_shift_class_fkey foreign key (shift_id, class_id)
    references public.shifts (id, class_id) on delete cascade,
  constraint cr_permissions_cr_scope_fkey foreign key (cr_id, class_id, shift_id)
    references public.students (id, class_id, shift_id) on delete restrict,
  constraint cr_permissions_action_format_check
    check (permission ~ '^[A-Z][A-Z0-9_]*$'),
  constraint cr_permissions_expiry_check check (expires_at > created_at),
  constraint cr_permissions_revoked_at_check check (
    revoked_at is null or revoked_at >= created_at
  )
);

comment on column public.cr_permissions.permission is
  'Action identifier such as START_ATTENDANCE; the final action catalogue is intentionally not fixed in v3.';

create table public.notices (
  id uuid primary key default gen_random_uuid(),
  created_by uuid not null references public.profiles (id) on delete restrict,
  title text not null,
  content text not null,
  target_class_id uuid references public.classes (id) on delete cascade,
  target_shift_id uuid,
  created_at timestamptz not null default now(),
  constraint notices_target_shift_class_fkey foreign key (target_shift_id, target_class_id)
    references public.shifts (id, class_id) on delete cascade,
  constraint notices_title_not_blank check (btrim(title) <> ''),
  constraint notices_content_not_blank check (btrim(content) <> ''),
  constraint notices_target_scope_check check (
    target_shift_id is null or target_class_id is not null
  )
);

create table public.assignments (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects (id) on delete cascade,
  created_by uuid not null references public.profiles (id) on delete restrict,
  title text not null,
  description text not null,
  due_at timestamptz not null,
  created_at timestamptz not null default now(),
  constraint assignments_title_not_blank check (btrim(title) <> ''),
  constraint assignments_description_not_blank check (btrim(description) <> '')
);

create table public.resources (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects (id) on delete cascade,
  uploaded_by uuid not null references public.profiles (id) on delete restrict,
  title text not null,
  storage_path text not null,
  resource_type text not null,
  created_at timestamptz not null default now(),
  constraint resources_title_not_blank check (btrim(title) <> ''),
  constraint resources_storage_path_not_blank check (btrim(storage_path) <> ''),
  constraint resources_type_not_blank check (btrim(resource_type) <> '')
);

create table public.previous_papers (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects (id) on delete cascade,
  uploaded_by uuid not null references public.profiles (id) on delete restrict,
  academic_year text not null,
  storage_path text not null,
  created_at timestamptz not null default now(),
  constraint previous_papers_academic_year_not_blank check (btrim(academic_year) <> ''),
  constraint previous_papers_storage_path_not_blank check (btrim(storage_path) <> '')
);

create table public.curriculum (
  id uuid primary key default gen_random_uuid(),
  subject_id uuid not null references public.subjects (id) on delete cascade,
  topic text not null,
  sequence integer not null,
  created_at timestamptz not null default now(),
  constraint curriculum_topic_not_blank check (btrim(topic) <> ''),
  constraint curriculum_sequence_positive check (sequence > 0),
  constraint curriculum_subject_sequence_key unique (subject_id, sequence)
);

create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  recipient_id uuid not null references public.profiles (id) on delete cascade,
  type text not null,
  title text not null,
  message text not null,
  is_read boolean not null default false,
  created_at timestamptz not null default now(),
  constraint notifications_type_not_blank check (btrim(type) <> ''),
  constraint notifications_title_not_blank check (btrim(title) <> ''),
  constraint notifications_message_not_blank check (btrim(message) <> '')
);

create index profiles_department_id_idx on public.profiles (department_id);
create index classes_department_id_idx on public.classes (department_id);
create index students_class_shift_status_idx on public.students (class_id, shift_id, status);
create index teachers_department_id_idx on public.teachers (department_id);
create index subjects_department_id_idx on public.subjects (department_id);
create index practical_groups_class_shift_idx on public.practical_groups (class_id, shift_id);
create index student_group_members_student_id_idx on public.student_group_members (student_id);
create index teacher_assignments_teacher_id_idx on public.teacher_assignments (teacher_id);
create index teacher_assignments_subject_id_idx on public.teacher_assignments (subject_id);
create index teacher_assignments_class_shift_idx on public.teacher_assignments (class_id, shift_id);
create index teacher_assignments_group_id_idx on public.teacher_assignments (group_id);
create index timetable_assignment_id_idx on public.timetable (teacher_assignment_id);
create index timetable_teacher_id_idx on public.timetable (teacher_id);
create index timetable_subject_id_idx on public.timetable (subject_id);
create index timetable_class_shift_day_time_idx
  on public.timetable (class_id, shift_id, day_of_week, start_time);
create index timetable_group_id_idx on public.timetable (group_id);
create index attendance_sessions_subject_id_idx on public.attendance_sessions (subject_id);
create index attendance_sessions_class_shift_status_idx
  on public.attendance_sessions (class_id, shift_id, status);
create index attendance_sessions_group_id_idx on public.attendance_sessions (group_id);
create index attendance_sessions_timetable_id_idx on public.attendance_sessions (timetable_id);
create index attendance_sessions_created_by_idx on public.attendance_sessions (created_by);
create index attendance_sessions_active_expiry_idx
  on public.attendance_sessions (expires_at) where status = 'active';
create index attendance_records_student_marked_at_idx
  on public.attendance_records (student_id, marked_at desc);
create index attendance_records_corrected_by_idx on public.attendance_records (corrected_by);
create index cr_permissions_teacher_id_idx on public.cr_permissions (teacher_id);
create index cr_permissions_cr_id_idx on public.cr_permissions (cr_id);
create index cr_permissions_class_shift_idx on public.cr_permissions (class_id, shift_id);
create index cr_permissions_subject_id_idx on public.cr_permissions (subject_id);
create index cr_permissions_cr_active_scope_idx
  on public.cr_permissions (cr_id, permission, class_id, shift_id, subject_id, expires_at)
  where revoked_at is null;
create index notices_created_by_idx on public.notices (created_by);
create index notices_target_scope_created_at_idx
  on public.notices (target_class_id, target_shift_id, created_at desc);
create index assignments_subject_due_at_idx on public.assignments (subject_id, due_at);
create index assignments_created_by_idx on public.assignments (created_by);
create index resources_subject_created_at_idx on public.resources (subject_id, created_at desc);
create index resources_uploaded_by_idx on public.resources (uploaded_by);
create index previous_papers_subject_year_idx
  on public.previous_papers (subject_id, academic_year);
create index previous_papers_uploaded_by_idx on public.previous_papers (uploaded_by);
create index notifications_recipient_unread_idx
  on public.notifications (recipient_id, created_at desc) where not is_read;
create index notifications_recipient_id_idx on public.notifications (recipient_id);

alter table public.profiles enable row level security;
alter table public.departments enable row level security;
alter table public.classes enable row level security;
alter table public.shifts enable row level security;
alter table public.students enable row level security;
alter table public.teachers enable row level security;
alter table public.subjects enable row level security;
alter table public.practical_groups enable row level security;
alter table public.student_group_members enable row level security;
alter table public.teacher_assignments enable row level security;
alter table public.timetable enable row level security;
alter table public.attendance_sessions enable row level security;
alter table public.attendance_records enable row level security;
alter table public.cr_permissions enable row level security;
alter table public.notices enable row level security;
alter table public.assignments enable row level security;
alter table public.resources enable row level security;
alter table public.previous_papers enable row level security;
alter table public.curriculum enable row level security;
alter table public.notifications enable row level security;
