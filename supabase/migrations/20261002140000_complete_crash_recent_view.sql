-- Migration: 20261002140000_complete_crash_recent_view.sql
--
-- The original crash_recent view omitted sdk_int, thread_name and breadcrumbs, which
-- are exactly the columns needed to diagnose OS-version-specific or background-thread
-- crashes. Found by querying the view against a real device report.
--
-- Dropped and recreated rather than replaced, because CREATE OR REPLACE VIEW cannot
-- reorder or rename existing columns. The grants are therefore re-applied below; the
-- view has no dependents, so nothing else needs fixing.

drop view if exists public.crash_recent;

create view public.crash_recent
with (security_invoker = true) as
select
  id,
  app,
  occurred_at,
  received_at,
  user_id,
  user_label,
  device_fingerprint,
  device_manufacturer,
  device_model,
  os_version,
  sdk_int,
  app_version,
  build_type,
  thread_name,
  exception_class,
  message,
  is_fatal,
  breadcrumbs,
  -- The full trace is kept on the row; the view trims it so a listing query stays
  -- readable. Query public.crash_reports directly when the whole trace is needed.
  left(stack_trace, 4000) as stack_trace_head
from public.crash_reports
order by received_at desc;

grant select on public.crash_recent to authenticated;