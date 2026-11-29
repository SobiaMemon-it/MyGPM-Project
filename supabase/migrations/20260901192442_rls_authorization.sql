create schema if not exists private;

revoke all on schema private from public;

create function private.is_admin()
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
        and role = 'admin'
    );
$$;

create function private.current_student_id()
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
  select student.id
  from public.students as student
  where student.profile_id = auth.uid();
$$;

create function private.current_teacher_id()
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
  select teacher.id
  from public.teachers as teacher
  where teacher.profile_id = auth.uid();
$$;

create function private.student_in_scope(
  p_class_id uuid,
  p_shift_id uuid,
  p_group_id uuid
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.students as student
    where student.profile_id = auth.uid()
      and student.class_id = p_class_id
      and student.shift_id = p_shift_id
      and (
        p_group_id is null
        or exists (
          select 1
          from public.student_group_members as membership
          where membership.student_id = student.id
            and membership.group_id = p_group_id
            and membership.class_id = student.class_id
            and membership.shift_id = student.shift_id
        )
      )
  );
$$;

create function private.teacher_has_any_assignment(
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
    select 1
    from public.teachers as teacher
    join public.teacher_assignments as assignment
      on assignment.teacher_id = teacher.id
    where teacher.profile_id = auth.uid()
      and (p_class_id is null or assignment.class_id = p_class_id)
      and (p_shift_id is null or assignment.shift_id = p_shift_id)
      and (p_subject_id is null or assignment.subject_id = p_subject_id)
  );
$$;

create function private.teacher_has_assignment(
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
    select 1
    from public.teachers as teacher
    join public.teacher_assignments as assignment
      on assignment.teacher_id = teacher.id
    where teacher.profile_id = auth.uid()
      and assignment.class_id = p_class_id
      and assignment.shift_id = p_shift_id
      and (p_subject_id is null or assignment.subject_id = p_subject_id)
      and (
        (p_group_id is null and assignment.group_id is null)
        or
        (p_group_id is not null and (
          assignment.group_id is null or assignment.group_id = p_group_id
        ))
      )
  );
$$;

create function private.has_active_cr_permission(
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
  select exists (
    select 1
    from public.students as student
    join public.cr_permissions as permission
      on permission.cr_id = student.id
    where student.profile_id = auth.uid()
      and permission.permission = p_permission
      and permission.class_id = p_class_id
      and permission.shift_id = p_shift_id
      and permission.revoked_at is null
      and permission.expires_at > statement_timestamp()
      and (
        (p_subject_id is null and permission.subject_id is null)
        or
        (p_subject_id is not null and (
          permission.subject_id is null or permission.subject_id = p_subject_id
        ))
      )
  );
$$;

create function private.can_access_department(p_department_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1
      from public.teachers as teacher
      where teacher.profile_id = auth.uid()
        and teacher.department_id = p_department_id
    )
    or exists (
      select 1
      from public.students as student
      join public.classes as class on class.id = student.class_id
      where student.profile_id = auth.uid()
        and class.department_id = p_department_id
    );
$$;

create function private.can_access_class(p_class_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1
      from public.students as student
      where student.profile_id = auth.uid()
        and student.class_id = p_class_id
    )
    or private.teacher_has_any_assignment(p_class_id, null, null);
$$;

create function private.can_access_shift(p_class_id uuid, p_shift_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or exists (
      select 1
      from public.students as student
      where student.profile_id = auth.uid()
        and student.class_id = p_class_id
        and student.shift_id = p_shift_id
    )
    or private.teacher_has_any_assignment(p_class_id, p_shift_id, null);
$$;

create function private.can_access_subject(p_subject_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or private.teacher_has_any_assignment(null, null, p_subject_id)
    or exists (
      select 1
      from public.students as student
      join public.teacher_assignments as assignment
        on assignment.class_id = student.class_id
       and assignment.shift_id = student.shift_id
       and assignment.subject_id = p_subject_id
      where student.profile_id = auth.uid()
        and (
          assignment.group_id is null
          or exists (
            select 1
            from public.student_group_members as membership
            where membership.student_id = student.id
              and membership.group_id = assignment.group_id
              and membership.class_id = student.class_id
              and membership.shift_id = student.shift_id
          )
        )
    );
$$;

create function private.can_access_academic_scope(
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
  select private.is_admin()
    or (
      private.student_in_scope(p_class_id, p_shift_id, p_group_id)
      and (p_subject_id is null or private.can_access_subject(p_subject_id))
    )
    or private.teacher_has_assignment(
      p_class_id,
      p_shift_id,
      p_subject_id,
      p_group_id
    );
$$;

create function private.can_view_student(p_student_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or p_student_id = private.current_student_id()
    or exists (
      select 1
      from public.students as target
      join public.teachers as teacher on teacher.profile_id = auth.uid()
      join public.teacher_assignments as assignment
        on assignment.teacher_id = teacher.id
       and assignment.class_id = target.class_id
       and assignment.shift_id = target.shift_id
      where target.id = p_student_id
        and (
          assignment.group_id is null
          or exists (
            select 1
            from public.student_group_members as membership
            where membership.student_id = target.id
              and membership.group_id = assignment.group_id
              and membership.class_id = target.class_id
              and membership.shift_id = target.shift_id
          )
        )
    );
$$;

create function private.can_view_teacher(p_teacher_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select private.is_admin()
    or p_teacher_id = private.current_teacher_id()
    or exists (
      select 1
      from public.students as student
      join public.teacher_assignments as assignment
        on assignment.teacher_id = p_teacher_id
       and assignment.class_id = student.class_id
       and assignment.shift_id = student.shift_id
      where student.profile_id = auth.uid()
        and (
          assignment.group_id is null
          or exists (
            select 1
            from public.student_group_members as membership
            where membership.student_id = student.id
              and membership.group_id = assignment.group_id
              and membership.class_id = student.class_id
              and membership.shift_id = student.shift_id
          )
        )
    );
$$;

create function private.can_view_profile(p_profile_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select auth.uid() is not null
    and (
      p_profile_id = auth.uid()
      or private.is_admin()
      or exists (
        select 1
        from public.students as student
        where student.profile_id = p_profile_id
          and private.can_view_student(student.id)
      )
      or exists (
        select 1
        from public.teachers as teacher
        where teacher.profile_id = p_profile_id
          and private.can_view_teacher(teacher.id)
      )
    );
$$;

create function private.can_read_attendance_record(p_record_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.attendance_records as record
    join public.attendance_sessions as session on session.id = record.session_id
    where record.id = p_record_id
      and (
        private.is_admin()
        or record.student_id = private.current_student_id()
        or private.teacher_has_assignment(
          session.class_id,
          session.shift_id,
          session.subject_id,
          session.group_id
        )
        or private.has_active_cr_permission(
          'CORRECT_ATTENDANCE',
          session.class_id,
          session.shift_id,
          session.subject_id
        )
      )
  );
$$;

create function private.can_read_notice(p_notice_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.notices as notice
    where notice.id = p_notice_id
      and auth.uid() is not null
      and (
        notice.target_class_id is null
        or private.is_admin()
        or exists (
          select 1
          from public.students as student
          where student.profile_id = auth.uid()
            and student.class_id = notice.target_class_id
            and (
              notice.target_shift_id is null
              or student.shift_id = notice.target_shift_id
            )
        )
        or private.teacher_has_any_assignment(
          notice.target_class_id,
          notice.target_shift_id,
          null
        )
      )
  );
$$;

revoke all privileges on all tables in schema public from anon, authenticated;

grant select on table
  public.profiles,
  public.departments,
  public.classes,
  public.shifts,
  public.students,
  public.teachers,
  public.subjects,
  public.practical_groups,
  public.student_group_members,
  public.teacher_assignments,
  public.timetable,
  public.attendance_sessions,
  public.attendance_records,
  public.cr_permissions,
  public.notices,
  public.assignments,
  public.resources,
  public.previous_papers,
  public.curriculum,
  public.notifications
to authenticated;

grant update (is_read) on table public.notifications to authenticated;

create policy profiles_select_authorized
on public.profiles for select to authenticated
using (private.can_view_profile(id));

create policy departments_select_authorized
on public.departments for select to authenticated
using (private.can_access_department(id));

create policy classes_select_authorized
on public.classes for select to authenticated
using (private.can_access_class(id));

create policy shifts_select_authorized
on public.shifts for select to authenticated
using (private.can_access_shift(class_id, id));

create policy students_select_authorized
on public.students for select to authenticated
using (private.can_view_student(id));

create policy teachers_select_authorized
on public.teachers for select to authenticated
using (private.can_view_teacher(id));

create policy subjects_select_authorized
on public.subjects for select to authenticated
using (private.can_access_subject(id));

create policy practical_groups_select_authorized
on public.practical_groups for select to authenticated
using (private.can_access_academic_scope(class_id, shift_id, null, id));

create policy student_group_members_select_authorized
on public.student_group_members for select to authenticated
using (
  private.is_admin()
  or student_id = private.current_student_id()
  or private.teacher_has_assignment(class_id, shift_id, null, group_id)
);

create policy teacher_assignments_select_authorized
on public.teacher_assignments for select to authenticated
using (
  private.can_access_academic_scope(class_id, shift_id, subject_id, group_id)
);

create policy timetable_select_authorized
on public.timetable for select to authenticated
using (
  private.can_access_academic_scope(class_id, shift_id, subject_id, group_id)
);

create policy attendance_sessions_select_authorized
on public.attendance_sessions for select to authenticated
using (
  private.can_access_academic_scope(class_id, shift_id, subject_id, group_id)
);

create policy attendance_records_select_authorized
on public.attendance_records for select to authenticated
using (private.can_read_attendance_record(id));

create policy cr_permissions_select_authorized
on public.cr_permissions for select to authenticated
using (
  private.is_admin()
  or cr_id = private.current_student_id()
  or teacher_id = private.current_teacher_id()
);

create policy notices_select_authorized
on public.notices for select to authenticated
using (private.can_read_notice(id));

create policy assignments_select_authorized
on public.assignments for select to authenticated
using (private.can_access_subject(subject_id));

create policy resources_select_authorized
on public.resources for select to authenticated
using (private.can_access_subject(subject_id));

create policy previous_papers_select_authorized
on public.previous_papers for select to authenticated
using (private.can_access_subject(subject_id));

create policy curriculum_select_authorized
on public.curriculum for select to authenticated
using (private.can_access_subject(subject_id));

create policy notifications_select_own
on public.notifications for select to authenticated
using (recipient_id = auth.uid());

create policy notifications_update_own
on public.notifications for update to authenticated
using (recipient_id = auth.uid())
with check (recipient_id = auth.uid());

create function public.start_attendance_session(
  p_subject_id uuid,
  p_class_id uuid,
  p_shift_id uuid,
  p_expires_at timestamptz,
  p_group_id uuid default null,
  p_timetable_id uuid default null,
  p_latitude double precision default null,
  p_longitude double precision default null,
  p_radius_meters double precision default null
)
returns public.attendance_sessions
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_now timestamptz := statement_timestamp();
  v_profile_id uuid := auth.uid();
  v_teacher_id uuid;
  v_session public.attendance_sessions;
begin
  if v_profile_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if not exists (select 1 from public.profiles where id = v_profile_id) then
    raise exception 'authenticated profile not found' using errcode = '42501';
  end if;

  if p_expires_at <= v_now then
    raise exception 'attendance expiry must be in the future' using errcode = '22023';
  end if;

  if not (
    (p_latitude is null and p_longitude is null and p_radius_meters is null)
    or
    (p_latitude is not null and p_longitude is not null and p_radius_meters is not null)
  ) then
    raise exception 'geofence latitude, longitude, and radius must be supplied together'
      using errcode = '22023';
  end if;

  if p_latitude is not null and (
    p_latitude not between -90 and 90
    or p_longitude not between -180 and 180
    or p_radius_meters <= 0
  ) then
    raise exception 'invalid geofence configuration' using errcode = '22023';
  end if;

  if p_timetable_id is not null and not exists (
    select 1
    from public.timetable as entry
    where entry.id = p_timetable_id
      and entry.subject_id = p_subject_id
      and entry.class_id = p_class_id
      and entry.shift_id = p_shift_id
      and entry.group_id is not distinct from p_group_id
  ) then
    raise exception 'timetable entry does not match the requested attendance scope'
      using errcode = '22023';
  end if;

  v_teacher_id := private.current_teacher_id();

  if v_teacher_id is not null then
    if not private.teacher_has_assignment(
      p_class_id,
      p_shift_id,
      p_subject_id,
      p_group_id
    ) then
      raise exception 'teacher is not assigned to the requested attendance scope'
        using errcode = '42501';
    end if;

    if p_timetable_id is not null and not exists (
      select 1
      from public.timetable
      where id = p_timetable_id
        and teacher_id = v_teacher_id
    ) then
      raise exception 'teacher cannot start another teacher''s timetable session'
        using errcode = '42501';
    end if;
  elsif not private.has_active_cr_permission(
    'START_ATTENDANCE',
    p_class_id,
    p_shift_id,
    p_subject_id
  ) then
    raise exception 'caller cannot start attendance for the requested scope'
      using errcode = '42501';
  end if;

  insert into public.attendance_sessions (
    subject_id,
    class_id,
    shift_id,
    group_id,
    timetable_id,
    created_by,
    started_at,
    expires_at,
    status,
    latitude,
    longitude,
    radius_meters
  ) values (
    p_subject_id,
    p_class_id,
    p_shift_id,
    p_group_id,
    p_timetable_id,
    v_profile_id,
    v_now,
    p_expires_at,
    'active',
    p_latitude,
    p_longitude,
    p_radius_meters
  )
  returning * into v_session;

  return v_session;
end;
$$;

create function public.mark_attendance(
  p_session_id uuid,
  p_latitude double precision,
  p_longitude double precision,
  p_accuracy_meters double precision,
  p_client_timestamp timestamptz
)
returns public.attendance_records
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_now timestamptz := statement_timestamp();
  v_student_id uuid;
  v_student public.students;
  v_session public.attendance_sessions;
  v_record public.attendance_records;
  v_distance_meters double precision;
  v_haversine double precision;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  v_student_id := private.current_student_id();
  if v_student_id is null then
    raise exception 'authenticated user is not a student' using errcode = '42501';
  end if;

  select *
  into strict v_student
  from public.students
  where id = v_student_id;

  select *
  into v_session
  from public.attendance_sessions
  where id = p_session_id
  for update;

  if not found then
    raise exception 'attendance session not found' using errcode = 'P0002';
  end if;

  if v_session.status <> 'active'
     or v_session.started_at > v_now
     or v_session.expires_at < v_now
     or v_session.ended_at is not null then
    raise exception 'attendance session is not active' using errcode = '22023';
  end if;

  if v_student.class_id <> v_session.class_id then
    raise exception 'student does not belong to the attendance session class'
      using errcode = '42501';
  end if;

  if v_student.shift_id <> v_session.shift_id then
    raise exception 'student does not belong to the attendance session shift'
      using errcode = '42501';
  end if;

  if v_session.group_id is not null and not exists (
    select 1
    from public.student_group_members
    where group_id = v_session.group_id
      and student_id = v_student.id
      and class_id = v_session.class_id
      and shift_id = v_session.shift_id
  ) then
    raise exception 'student does not belong to the attendance session practical group'
      using errcode = '42501';
  end if;

  if p_client_timestamp is null
     or p_client_timestamp < v_session.started_at
     or p_client_timestamp > v_session.expires_at
     or p_client_timestamp > v_now then
    raise exception 'client timestamp is outside the valid attendance window'
      using errcode = '22023';
  end if;

  if p_accuracy_meters is not null and p_accuracy_meters < 0 then
    raise exception 'location accuracy cannot be negative' using errcode = '22023';
  end if;

  if v_session.latitude is not null then
    if p_latitude is null or p_longitude is null or p_accuracy_meters is null then
      raise exception 'location and accuracy are required for this attendance session'
        using errcode = '22023';
    end if;

    if p_latitude not between -90 and 90 or p_longitude not between -180 and 180 then
      raise exception 'invalid attendance location' using errcode = '22023';
    end if;

    v_haversine :=
      power(sin(radians(p_latitude - v_session.latitude) / 2), 2)
      + cos(radians(v_session.latitude))
      * cos(radians(p_latitude))
      * power(sin(radians(p_longitude - v_session.longitude) / 2), 2);

    v_distance_meters := 6371000 * 2
      * asin(sqrt(least(1.0::double precision, v_haversine)));

    if v_distance_meters > v_session.radius_meters then
      raise exception 'attendance location is outside the configured geofence'
        using errcode = '22023';
    end if;
  elsif (p_latitude is null) <> (p_longitude is null) then
    raise exception 'attendance latitude and longitude must be supplied together'
      using errcode = '22023';
  end if;

  insert into public.attendance_records (
    session_id,
    student_id,
    status,
    marked_at,
    client_timestamp,
    latitude,
    longitude,
    accuracy_meters
  ) values (
    p_session_id,
    v_student_id,
    'present',
    v_now,
    p_client_timestamp,
    p_latitude,
    p_longitude,
    p_accuracy_meters
  )
  returning * into v_record;

  return v_record;
exception
  when unique_violation then
    raise exception 'attendance has already been marked for this session'
      using errcode = '23505';
end;
$$;

create function public.correct_attendance(
  p_record_id uuid,
  p_status text
)
returns public.attendance_records
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_profile_id uuid := auth.uid();
  v_record public.attendance_records;
  v_session public.attendance_sessions;
begin
  if v_profile_id is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  if p_status is null or btrim(p_status) = '' then
    raise exception 'attendance status is required' using errcode = '22023';
  end if;

  select *
  into v_record
  from public.attendance_records
  where id = p_record_id
  for update;

  if not found then
    raise exception 'attendance record not found' using errcode = 'P0002';
  end if;

  select *
  into strict v_session
  from public.attendance_sessions
  where id = v_record.session_id;

  if not private.teacher_has_assignment(
    v_session.class_id,
    v_session.shift_id,
    v_session.subject_id,
    v_session.group_id
  ) and not private.has_active_cr_permission(
    'CORRECT_ATTENDANCE',
    v_session.class_id,
    v_session.shift_id,
    v_session.subject_id
  ) then
    raise exception 'caller cannot correct attendance for this scope'
      using errcode = '42501';
  end if;

  update public.attendance_records
  set status = p_status,
      corrected_by = v_profile_id,
      corrected_at = statement_timestamp()
  where id = p_record_id
  returning * into v_record;

  return v_record;
end;
$$;

create function public.grant_cr_permission(
  p_cr_id uuid,
  p_permission text,
  p_class_id uuid,
  p_shift_id uuid,
  p_expires_at timestamptz,
  p_subject_id uuid default null
)
returns public.cr_permissions
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_teacher_id uuid;
  v_permission public.cr_permissions;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  v_teacher_id := private.current_teacher_id();
  if v_teacher_id is null then
    raise exception 'authenticated user is not a teacher' using errcode = '42501';
  end if;

  if p_permission is null or p_permission !~ '^[A-Z][A-Z0-9_]*$' then
    raise exception 'invalid CR permission identifier' using errcode = '22023';
  end if;

  if p_expires_at <= statement_timestamp() then
    raise exception 'CR permission expiry must be in the future' using errcode = '22023';
  end if;

  if not exists (
    select 1
    from public.students
    where id = p_cr_id
      and class_id = p_class_id
      and shift_id = p_shift_id
  ) then
    raise exception 'CR does not belong to the requested class and shift'
      using errcode = '22023';
  end if;

  if not private.teacher_has_assignment(
    p_class_id,
    p_shift_id,
    p_subject_id,
    null
  ) then
    raise exception 'teacher cannot grant permission for the requested scope'
      using errcode = '42501';
  end if;

  insert into public.cr_permissions (
    teacher_id,
    cr_id,
    permission,
    class_id,
    shift_id,
    subject_id,
    expires_at
  ) values (
    v_teacher_id,
    p_cr_id,
    p_permission,
    p_class_id,
    p_shift_id,
    p_subject_id,
    p_expires_at
  )
  returning * into v_permission;

  return v_permission;
end;
$$;

create function public.revoke_cr_permission(p_permission_id uuid)
returns public.cr_permissions
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_teacher_id uuid;
  v_permission public.cr_permissions;
begin
  if auth.uid() is null then
    raise exception 'authentication required' using errcode = '28000';
  end if;

  v_teacher_id := private.current_teacher_id();
  if v_teacher_id is null then
    raise exception 'authenticated user is not a teacher' using errcode = '42501';
  end if;

  select *
  into v_permission
  from public.cr_permissions
  where id = p_permission_id
  for update;

  if not found then
    raise exception 'CR permission not found' using errcode = 'P0002';
  end if;

  if v_permission.teacher_id <> v_teacher_id then
    raise exception 'teacher cannot revoke another teacher''s CR permission'
      using errcode = '42501';
  end if;

  if v_permission.revoked_at is null then
    update public.cr_permissions
    set revoked_at = statement_timestamp()
    where id = p_permission_id
    returning * into v_permission;
  end if;

  return v_permission;
end;
$$;

revoke all on all functions in schema public from public, anon, authenticated;
revoke all on all functions in schema private from public, anon, authenticated;

grant usage on schema private to authenticated;

grant execute on function private.is_admin() to authenticated;
grant execute on function private.current_student_id() to authenticated;
grant execute on function private.current_teacher_id() to authenticated;
grant execute on function private.student_in_scope(uuid, uuid, uuid) to authenticated;
grant execute on function private.teacher_has_any_assignment(uuid, uuid, uuid) to authenticated;
grant execute on function private.teacher_has_assignment(uuid, uuid, uuid, uuid) to authenticated;
grant execute on function private.has_active_cr_permission(text, uuid, uuid, uuid) to authenticated;
grant execute on function private.can_access_department(uuid) to authenticated;
grant execute on function private.can_access_class(uuid) to authenticated;
grant execute on function private.can_access_shift(uuid, uuid) to authenticated;
grant execute on function private.can_access_subject(uuid) to authenticated;
grant execute on function private.can_access_academic_scope(uuid, uuid, uuid, uuid) to authenticated;
grant execute on function private.can_view_student(uuid) to authenticated;
grant execute on function private.can_view_teacher(uuid) to authenticated;
grant execute on function private.can_view_profile(uuid) to authenticated;
grant execute on function private.can_read_attendance_record(uuid) to authenticated;
grant execute on function private.can_read_notice(uuid) to authenticated;

grant execute on function public.start_attendance_session(
  uuid, uuid, uuid, timestamptz, uuid, uuid, double precision, double precision, double precision
) to authenticated;
grant execute on function public.mark_attendance(
  uuid, double precision, double precision, double precision, timestamptz
) to authenticated;
grant execute on function public.correct_attendance(uuid, text) to authenticated;
grant execute on function public.grant_cr_permission(
  uuid, text, uuid, uuid, timestamptz, uuid
) to authenticated;
grant execute on function public.revoke_cr_permission(uuid) to authenticated;
