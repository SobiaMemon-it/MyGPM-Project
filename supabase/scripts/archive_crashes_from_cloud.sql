-- Archives crash reports from the hosted project into the local database.
--
-- NOTE: `supabase db pull` does NOT move data. It pulls schema only. This is the data
-- path, and it needs no extra tooling: the hosted project already has the Supabase CLI
-- credentials linked, so both halves can be driven with `supabase db query`.
--
-- Run order, once per day (before the 30-day purge rolls up anything away):
--
--   1. LOCAL  - one time only, creates the watermark table:
--        supabase db query --local --file supabase/scripts/archive_crashes_local_setup.sql
--
--   2. CLOUD  - emit INSERT statements for rows not yet archived:
--        supabase db query --linked --file supabase/scripts/archive_crashes_from_cloud.sql > replay.sql
--
--   3. LOCAL  - replay them, then advance the watermark:
--        supabase db query --local --file replay.sql
--        supabase db query --local --file supabase/scripts/archive_crashes_mark_done.sql
--
-- crash_monthly_rollups is kept indefinitely and needs no archiving.

-- ===========================================================================
-- CLOUD: emit INSERT statements for rows newer than the local watermark.
-- The watermark is read from the local database, so supply it with \set or edit
-- the :since literal below to the value returned by step 1's "latest archived" query.
-- ===========================================================================

-- Every placeholder is %L, never %s. `format('%s', NULL)` yields an empty string and
-- would emit invalid SQL (a bare `,,` where sdk_int belongs); `%L` renders NULL as the
-- keyword NULL and any other value as a correctly quoted literal.
select format(
  'insert into public.crash_reports (id, app, occurred_at, received_at, user_id, user_label, device_fingerprint, device_manufacturer, device_model, os_version, sdk_int, app_version, build_type, thread_name, exception_class, message, stack_trace, is_fatal, breadcrumbs) values (%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%L);',
  id, app, occurred_at, received_at, user_id, user_label, device_fingerprint,
  device_manufacturer, device_model, os_version, sdk_int, app_version, build_type,
  thread_name, exception_class, message, stack_trace, is_fatal, breadcrumbs::text
) as insert_statement
from public.crash_reports
where received_at > timestamptz '2000-01-01'   -- <-- replace with the local watermark
order by received_at;