-- Migration: 20260924110000_flexible_timetable_teachers.sql
-- Allow timetable entries without requiring an active teacher auth account upfront

alter table public.timetable alter column teacher_assignment_id drop not null;
alter table public.timetable alter column teacher_id drop not null;

create or replace function public.validate_timetable_assignment_scope()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if new.teacher_assignment_id is not null then
    if not exists (
      select 1
      from public.teacher_assignments as assignment
      where assignment.id = new.teacher_assignment_id
        and (new.teacher_id is null or assignment.teacher_id = new.teacher_id)
        and assignment.subject_id = new.subject_id
        and assignment.class_id = new.class_id
        and assignment.shift_id = new.shift_id
        and assignment.group_id is not distinct from new.group_id
    ) then
      raise exception 'timetable scope must match its teacher assignment'
        using errcode = '23514';
    end if;
  end if;

  return new;
end;
$$;
