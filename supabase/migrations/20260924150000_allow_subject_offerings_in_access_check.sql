-- Migration: 20260924150000_allow_subject_offerings_in_access_check.sql
-- Allow student access to subjects through active subject_offerings and timetable entries

create or replace function private.can_access_subject(p_subject_id uuid)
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
