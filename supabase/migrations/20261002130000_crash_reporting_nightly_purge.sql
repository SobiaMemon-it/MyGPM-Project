-- Migration: 20261002130000_crash_reporting_nightly_purge.sql
--
-- Schedules the rollup-and-purge job that 20261002120000 created but did not schedule.
--
-- Kept in its own migration because creating the pg_cron extension can fail on some
-- self-hosted setups. If it fails here, the defence-in-depth still holds: report_crash
-- runs the same purge opportunistically (one call in fifty) and always enforces the row
-- ceiling, so raw crash rows cannot grow without bound even with no scheduler at all.
--
-- 03:23 rather than 03:00 to avoid the top-of-hour rush seen across hosted projects.

create extension if not exists pg_cron with schema extensions;

grant usage on schema cron to postgres;

-- Idempotent: re-running does not create a second schedule.
select cron.schedule(
  'rollup-purge-crash-reports',
  '23 3 * * *',
  $$select private.rollup_and_purge_crash_reports()$$
)
where not exists (
  select 1 from cron.job where jobname = 'rollup-purge-crash-reports'
);