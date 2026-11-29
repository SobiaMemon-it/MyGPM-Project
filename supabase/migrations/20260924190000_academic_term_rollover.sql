-- Academic-term lifecycle, student history, and controlled semester rollover.

create table public.academic_terms (
  id uuid primary key default gen_random_uuid(),
  academic_year text not null,
  year_start smallint not null,
  term_type text not null,
  starts_on date not null,
  ends_on date not null,
  status text not null default 'upcoming',
  rollover_completed_at timestamptz,
  rollover_completed_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint academic_terms_year_start_check check (year_start between 2000 and 2200),
  constraint academic_terms_type_check check (term_type in ('odd', 'even')),
  constraint academic_terms_status_check check (status in ('upcoming', 'current', 'rollover_required', 'closed')),
  constraint academic_terms_dates_check check (starts_on <= ends_on),
  constraint academic_terms_year_type_key unique (year_start, term_type)
);

create unique index academic_terms_one_current_idx
  on public.academic_terms ((status in ('current', 'rollover_required')))
  where status in ('current', 'rollover_required');

create table public.student_academic_enrollments (
  id uuid primary key default gen_random_uuid(),
  student_id uuid not null references public.students(id) on delete restrict,
  class_id uuid not null references public.classes(id) on delete restrict,
  shift_id uuid not null references public.shifts(id) on delete restrict,
  semester smallint not null,
  academic_year text not null,
  started_on date not null default current_date,
  ended_on date,
  completion_reason text,
  is_current boolean not null default true,
  created_at timestamptz not null default now(),
  constraint student_academic_enrollments_semester_check check (semester between 1 and 6),
  constraint student_academic_enrollments_dates_check check (ended_on is null or ended_on >= started_on),
  constraint student_academic_enrollments_current_end_check check (
    (is_current and ended_on is null) or (not is_current and ended_on is not null)
  )
);

create unique index student_academic_enrollments_one_current_idx
  on public.student_academic_enrollments(student_id)
  where is_current;

create index student_academic_enrollments_history_idx
  on public.student_academic_enrollments(student_id, started_on desc);

alter table public.academic_terms enable row level security;
alter table public.student_academic_enrollments enable row level security;

create policy academic_terms_staff_read on public.academic_terms
  for select to authenticated
  using (private.can_provision_students());

create policy student_enrollment_history_self_or_staff_read
  on public.student_academic_enrollments
  for select to authenticated
  using (
    private.can_provision_students()
    or student_id = private.current_student_id()
  );

-- Keep historical enrollment records synchronized for all student creation and reassignment paths.
create or replace function public.sync_student_academic_enrollment()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_semester smallint;
  v_academic_year text;
begin
  select semester, academic_year
  into v_semester, v_academic_year
  from public.classes
  where id = new.class_id;

  if tg_op = 'INSERT' then
    insert into public.student_academic_enrollments (
      student_id, class_id, shift_id, semester, academic_year, started_on, is_current
    ) values (
      new.id, new.class_id, new.shift_id, v_semester, v_academic_year, current_date, true
    ) on conflict do nothing;
  elsif old.class_id is distinct from new.class_id
     or old.shift_id is distinct from new.shift_id then
    update public.student_academic_enrollments
    set is_current = false,
        ended_on = current_date,
        completion_reason = coalesce(completion_reason, 'promoted')
    where student_id = new.id and is_current;

    insert into public.student_academic_enrollments (
      student_id, class_id, shift_id, semester, academic_year, started_on, is_current
    ) values (
      new.id, new.class_id, new.shift_id, v_semester, v_academic_year, current_date, true
    );
  elsif old.status is distinct from new.status and new.status = 'completed' then
    update public.student_academic_enrollments
    set is_current = false,
        ended_on = current_date,
        completion_reason = 'completed_program'
    where student_id = new.id and is_current;
  end if;

  return new;
end;
$$;

revoke all on function public.sync_student_academic_enrollment() from public;

create trigger sync_student_academic_enrollment_trigger
after insert or update of class_id, shift_id, status on public.students
for each row execute function public.sync_student_academic_enrollment();

insert into public.student_academic_enrollments (
  student_id, class_id, shift_id, semester, academic_year, started_on, is_current
)
select s.id, s.class_id, s.shift_id, c.semester, c.academic_year, current_date, true
from public.students s
join public.classes c on c.id = s.class_id
where s.status = 'active'
on conflict do nothing;

create or replace function private.academic_year_start(p_value text)
returns integer
language sql
immutable
set search_path = ''
as $$
  select nullif(substring(p_value from '(20[0-9]{2})'), '')::integer;
$$;

create or replace function public.admin_save_academic_year(
  p_year_start integer,
  p_odd_starts_on date,
  p_odd_ends_on date,
  p_even_starts_on date,
  p_even_ends_on date
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_year text;
  v_now date := current_date;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can manage academic terms' using errcode = '42501';
  end if;
  if p_year_start < 2000 or p_year_start > 2200 then
    raise exception 'Academic year is invalid';
  end if;
  if p_odd_starts_on > p_odd_ends_on or p_even_starts_on > p_even_ends_on then
    raise exception 'Term start date must be before its end date';
  end if;
  if p_odd_ends_on >= p_even_starts_on then
    raise exception 'Odd term must end before the even term starts';
  end if;

  v_year := p_year_start::text || '-' || right((p_year_start + 1)::text, 2);

  insert into public.academic_terms (
    academic_year, year_start, term_type, starts_on, ends_on, status, updated_at
  ) values (
    v_year, p_year_start, 'odd', p_odd_starts_on, p_odd_ends_on,
    case
      when v_now between p_odd_starts_on and p_odd_ends_on then 'current'
      when v_now > p_odd_ends_on then 'rollover_required'
      else 'upcoming'
    end,
    now()
  ) on conflict (year_start, term_type) do update
  set academic_year = excluded.academic_year,
      starts_on = excluded.starts_on,
      ends_on = excluded.ends_on,
      status = case
        when public.academic_terms.rollover_completed_at is not null then 'closed'
        when v_now between excluded.starts_on and excluded.ends_on then 'current'
        when v_now > excluded.ends_on then 'rollover_required'
        else 'upcoming'
      end,
      updated_at = now();

  insert into public.academic_terms (
    academic_year, year_start, term_type, starts_on, ends_on, status, updated_at
  ) values (
    v_year, p_year_start, 'even', p_even_starts_on, p_even_ends_on,
    case
      when v_now between p_even_starts_on and p_even_ends_on then 'current'
      when v_now > p_even_ends_on then 'rollover_required'
      else 'upcoming'
    end,
    now()
  ) on conflict (year_start, term_type) do update
  set academic_year = excluded.academic_year,
      starts_on = excluded.starts_on,
      ends_on = excluded.ends_on,
      status = case
        when public.academic_terms.rollover_completed_at is not null then 'closed'
        when v_now between excluded.starts_on and excluded.ends_on then 'current'
        when v_now > excluded.ends_on then 'rollover_required'
        else 'upcoming'
      end,
      updated_at = now();

  return public.admin_get_academic_term_state(p_year_start);
end;
$$;

create or replace function public.admin_get_academic_term_state(p_year_start integer default null)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_year_start integer;
  v_terms jsonb;
  v_current jsonb;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can view academic terms' using errcode = '42501';
  end if;

  update public.academic_terms
  set status = 'rollover_required', updated_at = now()
  where status = 'current' and ends_on < current_date and rollover_completed_at is null;

  v_year_start := coalesce(
    p_year_start,
    (select year_start from public.academic_terms
     where status in ('current', 'rollover_required')
     order by starts_on desc limit 1),
    extract(year from current_date)::integer
  );

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', id,
    'academic_year', academic_year,
    'year_start', year_start,
    'term_type', term_type,
    'starts_on', starts_on,
    'ends_on', ends_on,
    'status', status,
    'rollover_completed_at', rollover_completed_at
  ) order by starts_on), '[]'::jsonb)
  into v_terms
  from public.academic_terms
  where year_start = v_year_start;

  select jsonb_build_object(
    'id', id,
    'academic_year', academic_year,
    'year_start', year_start,
    'term_type', term_type,
    'starts_on', starts_on,
    'ends_on', ends_on,
    'status', status
  ) into v_current
  from public.academic_terms
  where status in ('current', 'rollover_required')
  order by starts_on desc
  limit 1;

  return jsonb_build_object(
    'year_start', v_year_start,
    'terms', v_terms,
    'active_term', v_current,
    'rollover_required', coalesce((v_current->>'status') = 'rollover_required', false)
  );
end;
$$;

create or replace function public.admin_preview_academic_rollover(p_term_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_term public.academic_terms%rowtype;
  v_target_year_start integer;
  v_promote_count integer;
  v_complete_count integer;
  v_missing jsonb;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can preview rollover' using errcode = '42501';
  end if;

  select * into v_term from public.academic_terms where id = p_term_id;
  if v_term.id is null then raise exception 'Academic term not found'; end if;

  v_target_year_start := case when v_term.term_type = 'even' then v_term.year_start + 1 else v_term.year_start end;

  select count(*) filter (where c.semester < 6),
         count(*) filter (where c.semester = 6)
  into v_promote_count, v_complete_count
  from public.students s
  join public.classes c on c.id = s.class_id
  where s.status = 'active'
    and private.academic_year_start(c.academic_year) = v_term.year_start
    and ((v_term.term_type = 'odd' and c.semester in (1,3,5))
      or (v_term.term_type = 'even' and c.semester in (2,4,6)));

  select coalesce(jsonb_agg(jsonb_build_object(
    'department_code', d.code,
    'current_semester', source.semester,
    'target_semester', source.semester + 1,
    'target_academic_year', v_target_year_start::text || '-' || right((v_target_year_start + 1)::text, 2),
    'shift_name', source_shift.name,
    'student_count', missing.student_count
  )), '[]'::jsonb)
  into v_missing
  from (
    select s.class_id, s.shift_id, count(*) student_count
    from public.students s
    join public.classes c on c.id = s.class_id
    where s.status = 'active'
      and c.semester < 6
      and private.academic_year_start(c.academic_year) = v_term.year_start
      and ((v_term.term_type = 'odd' and c.semester in (1,3,5))
        or (v_term.term_type = 'even' and c.semester in (2,4)))
    group by s.class_id, s.shift_id
  ) missing
  join public.classes source on source.id = missing.class_id
  join public.departments d on d.id = source.department_id
  join public.shifts source_shift on source_shift.id = missing.shift_id
  where not exists (
    select 1
    from public.classes target
    join public.shifts target_shift on target_shift.class_id = target.id
    where target.department_id = source.department_id
      and target.semester = source.semester + 1
      and private.academic_year_start(target.academic_year) = v_target_year_start
      and lower(target_shift.name) = lower(source_shift.name)
  );

  return jsonb_build_object(
    'term_id', v_term.id,
    'term_type', v_term.term_type,
    'academic_year', v_term.academic_year,
    'promote_count', coalesce(v_promote_count, 0),
    'complete_count', coalesce(v_complete_count, 0),
    'missing_targets', v_missing,
    'can_confirm', jsonb_array_length(v_missing) = 0
  );
end;
$$;

create or replace function public.admin_confirm_academic_rollover(p_term_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_term public.academic_terms%rowtype;
  v_preview jsonb;
  v_target_year_start integer;
  v_student record;
  v_target_class_id uuid;
  v_target_shift_id uuid;
  v_promoted integer := 0;
  v_completed integer := 0;
begin
  if not private.can_provision_students() then
    raise exception 'Only authenticated teachers and admins can confirm rollover' using errcode = '42501';
  end if;

  select * into v_term from public.academic_terms where id = p_term_id for update;
  if v_term.id is null then raise exception 'Academic term not found'; end if;
  if v_term.rollover_completed_at is not null then raise exception 'This term has already been rolled over'; end if;
  if v_term.ends_on >= current_date then raise exception 'This term has not ended yet'; end if;

  v_preview := public.admin_preview_academic_rollover(p_term_id);
  if not coalesce((v_preview->>'can_confirm')::boolean, false) then
    raise exception 'Create all missing target classes and shifts before confirming rollover';
  end if;

  v_target_year_start := case when v_term.term_type = 'even' then v_term.year_start + 1 else v_term.year_start end;

  for v_student in
    select s.id, s.class_id, s.shift_id, c.department_id, c.semester, sh.name shift_name
    from public.students s
    join public.classes c on c.id = s.class_id
    join public.shifts sh on sh.id = s.shift_id
    where s.status = 'active'
      and private.academic_year_start(c.academic_year) = v_term.year_start
      and ((v_term.term_type = 'odd' and c.semester in (1,3,5))
        or (v_term.term_type = 'even' and c.semester in (2,4,6)))
    for update of s
  loop
    if v_student.semester = 6 then
      update public.students set status = 'completed' where id = v_student.id;
      v_completed := v_completed + 1;
    else
      select target.id, target_shift.id
      into v_target_class_id, v_target_shift_id
      from public.classes target
      join public.shifts target_shift on target_shift.class_id = target.id
      where target.department_id = v_student.department_id
        and target.semester = v_student.semester + 1
        and private.academic_year_start(target.academic_year) = v_target_year_start
        and lower(target_shift.name) = lower(v_student.shift_name)
      limit 1;

      update public.students
      set class_id = v_target_class_id, shift_id = v_target_shift_id
      where id = v_student.id;
      v_promoted := v_promoted + 1;
    end if;
  end loop;

  update public.academic_terms
  set status = 'closed', rollover_completed_at = now(), rollover_completed_by = auth.uid(), updated_at = now()
  where id = p_term_id;

  update public.academic_terms
  set status = case when current_date between starts_on and ends_on then 'current' else 'upcoming' end,
      updated_at = now()
  where starts_on > v_term.starts_on and status = 'upcoming';

  return jsonb_build_object('success', true, 'promoted_count', v_promoted, 'completed_count', v_completed);
end;
$$;

-- Completed students no longer resolve as the current student in RLS and student RPCs.
create or replace function private.current_student_id()
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
  select student.id
  from public.students as student
  where student.profile_id = auth.uid()
    and student.status = 'active';
$$;

revoke all on function public.admin_save_academic_year(integer, date, date, date, date) from public;
revoke all on function public.admin_get_academic_term_state(integer) from public;
revoke all on function public.admin_preview_academic_rollover(uuid) from public;
revoke all on function public.admin_confirm_academic_rollover(uuid) from public;

grant execute on function public.admin_save_academic_year(integer, date, date, date, date) to authenticated;
grant execute on function public.admin_get_academic_term_state(integer) to authenticated;
grant execute on function public.admin_preview_academic_rollover(uuid) to authenticated;
grant execute on function public.admin_confirm_academic_rollover(uuid) to authenticated;
