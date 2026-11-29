-- Migration: 20261002150000_profile_first_name.sql
--
-- The dashboard greets students by the first word of profiles.full_name, but the
-- official roster stores names surname-first ("AGRAWAL AMAN RAJESH"), so students were
-- greeted by their surname. There was no field that recorded the given name, so any
-- client had to guess.
--
-- This adds an explicit first_name, backfills it once under a documented rule, and keeps
-- it correct for new rows with a trigger.
--
-- The backfill rule and its known limitation:
--   * 3 or more words -> the second word is the given name. Correct for all 139 real
--     roster students, which are SURNAME given [middle...] patronymic.
--   * exactly 2 words -> the first word is used. Correct for the 41 synthetic FY/SY
--     students, which were generated given-first ("Aarav Patel").
--   * A two-word real name is genuinely ambiguous and this rule guesses. It is applied
--     here, once, rather than in every client, so a wrong value is a single UPDATE.
--
-- The column stays nullable: every existing insert lists its columns explicitly and
-- would otherwise need updating in roughly 150 places. The trigger fills it for new
-- rows, and the clients fall back to the full name when it is absent.

alter table public.profiles add column if not exists first_name text;

comment on column public.profiles.first_name is
  'Given name, used for greetings. Derived from full_name when not supplied explicitly.';

-- ---------------------------------------------------------------------------
-- Backfill existing rows
-- ---------------------------------------------------------------------------
update public.profiles p
   set first_name = case
     when array_length(string_to_array(btrim(p.full_name), ' '), 1) >= 3
       then split_part(btrim(p.full_name), ' ', 2)
     else split_part(btrim(p.full_name), ' ', 1)
   end
 where p.first_name is null;

-- ---------------------------------------------------------------------------
-- Keep it correct for rows inserted from now on
-- ---------------------------------------------------------------------------
create or replace function private.derive_profile_first_name()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if new.first_name is null or btrim(new.first_name) = '' then
    new.first_name := case
      when array_length(string_to_array(btrim(new.full_name), ' '), 1) >= 3
        then split_part(btrim(new.full_name), ' ', 2)
      else split_part(btrim(new.full_name), ' ', 1)
    end;
  end if;
  return new;
end;
$$;

drop trigger if exists profiles_derive_first_name on public.profiles;
create trigger profiles_derive_first_name
before insert or update of full_name on public.profiles
for each row execute function private.derive_profile_first_name();

revoke all on function private.derive_profile_first_name() from public, anon, authenticated;

-- A present value must be usable; an absent one is allowed.
alter table public.profiles
  drop constraint if exists profiles_first_name_not_blank;
alter table public.profiles
  add constraint profiles_first_name_not_blank
  check (first_name is null or btrim(first_name) <> '');