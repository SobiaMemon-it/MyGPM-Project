-- Archives crash reports from the hosted project into the local database.
--
-- Run the two blocks in order:
--   1. in Supabase Dashboard -> SQL Editor (or `supabase db query --linked --file`)
--      This prints INSERT statements for rows newer than the last archived mark.
--   2. in the local database (`supabase db query --local --file` on the replay file).
--
-- `supabase db pull` does NOT move data; it pulls schema only. This is the data path.
--
-- To avoid re-copying rows, move the watermark forward after a successful replay:
--   update public.crash_archive_state set archived_through = '<timestamp>';
--
-- Raw rows are purged 30 days after receipt, so archive sooner than that if you want
-- to keep the full traces. crash_monthly_rollups is kept indefinitely and does not
-- need archiving at all.

-- ---------- 1. run against the CLOUD database ----------

select format(
  'insert into public.crash_reports (id, app, occurred_at, received_at, user_id, user_label, device_fingerprint, device_manufacturer, device_model, os_version, sdk_int, app_version, build_type, thread_name, exception_class, message, stack_trace, is_fatal, breadcrumbs) values (%L,%L,%L,%L,%L,%L,%L,%L,%L,%L,%s,%L,%L,%L,%L,%L,%L,%s,%L);',
  id, app, occurred_at, received_at, user_id, user_label, device_fingerprint,
  device_manufacturer, device_model, os_version, sdk_int, app_version, build_type,
  thread_name, exception_class, message, stack_trace, is_fatal,
  breadcrumbs::text
) as insert_statement
from public.crash_reports
where received_at > coalesce(
  (select archived_through from public.crash_archive_state where id = 1),
  now() - interval '1 day'
)
order by received_at;

-- Rollups never expire, so archiving them is optional and usually not worth it.
-- select * from public.crash_rollups_monthly order by month;

-- Watermark to record once the replay succeeds:
-- select now() as archived_through;