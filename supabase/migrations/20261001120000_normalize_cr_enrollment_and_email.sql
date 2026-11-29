-- Migration: 20261001120000_normalize_cr_enrollment_and_email.sql
--
-- The First Year and Second Year class representatives were seeded with
-- placeholder enrollment numbers (FYCR001 / SYCR001) and hand-written addresses
-- (cr.fy.first@gpm.ac.in / cr.sy.second@gpm.ac.in). Both broke the project-wide
-- convention:
--
--   * an enrollment number is <shift><year>IF<sequence>, e.g. SS24IF002
--   * the login address is simply that enrollment number lowercased
--
-- The descriptive addresses also meant the student client's enrollment-number
-- login, which derives <enrollment>@gpm.ac.in, could never resolve these two
-- accounts even though they are rows in public.students.
--
-- Deliberately left alone:
--   * the synthetic FY/SY rosters (FY1IF001, SY2IF001, ...). Their addresses are
--     already derived and non-descriptive, and the students are placeholders that
--     will be replaced by the real class lists.
--   * teachers. public.profiles gives them no enrollment number to derive from,
--     so a name-based address is the only sensible form.
--
-- No enrollment-format CHECK constraint is added here: the synthetic FY/SY
-- rosters still deviate, so enforcing it would reject a fresh reset. Add it once
-- those placeholders are replaced.
--
-- auth.users.id is intentionally left untouched. It is a uuid_generate_v5 of the
-- *old* address, but profiles.id cascades from it, so regenerating the id would
-- delete the profile and everything hanging off it.

do $$
declare
  v_row record;
  v_user_id uuid;
  v_new_email text;
begin
  for v_row in
    select * from (values
      ('cr.fy.first@gpm.ac.in',  'FYCR001', 'FS25IF011'),
      ('cr.sy.second@gpm.ac.in', 'SYCR001', 'SS24IF028')
    ) as t(old_email, old_enrollment, new_enrollment)
  loop
    v_new_email := lower(v_row.new_enrollment) || '@gpm.ac.in';

    if exists (select 1 from auth.users where email = v_new_email) then
      raise exception 'target address % is already taken', v_new_email;
    end if;

    select p.id into v_user_id
      from public.profiles p
      join auth.users u on u.id = p.id
     where u.email = v_row.old_email
       and p.role = 'cr';

    -- Already migrated, or the fixture is gone: nothing to do.
    if v_user_id is null then
      continue;
    end if;

    update public.profiles
       set enrollment_number = v_row.new_enrollment,
           updated_at = now()
     where id = v_user_id
       and enrollment_number is distinct from v_row.new_enrollment;

    update auth.users
       set email = v_new_email,
           updated_at = now()
     where id = v_user_id
       and email is distinct from v_new_email;
  end loop;
end $$;