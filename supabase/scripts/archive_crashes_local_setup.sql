-- LOCAL ONLY. One-time setup for the crash archive.
--
-- This table exists purely in the local development database to remember how far the
-- archive has progressed. It is deliberately not part of the hosted schema, so a
-- `db push` never creates it and a `db reset` on cloud is unaffected.

create table if not exists public.crash_archive_state (
  id integer primary key default 1,
  archived_through timestamptz not null default timestamptz '2000-01-01',
  -- one row only, so the archive always has a single unambiguous watermark
  constraint crash_archive_state_singleton check (id = 1)
);

insert into public.crash_archive_state (id, archived_through)
values (1, timestamptz '2000-01-01')
on conflict (id) do nothing;

select archived_through from public.crash_archive_state;