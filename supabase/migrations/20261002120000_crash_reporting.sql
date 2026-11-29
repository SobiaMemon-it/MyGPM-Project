-- Migration: 20261002120000_crash_reporting.sql
--
-- Fatal-crash collection for both Android clients.
--
-- Design constraints:
--   * free-tier project: the table must stay small and must never be able to grow
--     without bound, including if the public ingest endpoint is abused;
--   * a crash frequently kills the process mid-request, so the auth session may be
--     gone by the time a report could be sent. Ingest is therefore a SECURITY DEFINER
--     function callable by `anon`, while reads stay behind RLS.
--
-- Defences against the anon write path being spammed, in layers:
--   1. per-device hourly rate limit, checked inside the ingest function;
--   2. an absolute row ceiling, which drops the oldest rows when exceeded;
--   3. an age-based purge that rolls up first, so long-term trends survive.
--
-- Retention is 30 days for raw rows. Monthly rollups are kept indefinitely and carry
-- no student identifiers, so the window in which student PII sits in cloud stays short.

-- ===========================================================================
-- 1. Raw crash rows
-- ===========================================================================
create table public.crash_reports (
  id uuid primary key default gen_random_uuid(),
  -- which client produced the report
  app text not null,
  constraint crash_reports_app_check check (app in ('student', 'staff')),
  -- when the client observed the crash
  occurred_at timestamptz not null,
  -- when this database accepted it; retention is measured from here
  received_at timestamptz not null default now(),
  -- best effort: null when the session was already gone
  user_id uuid references public.profiles (id) on delete set null,
  -- e.g. an enrollment number. Nullable, and never required.
  user_label text,
  -- stable per-install id used for rate limiting; not a hardware identifier
  device_fingerprint text,
  device_manufacturer text,
  device_model text,
  os_version text,
  sdk_int integer,
  app_version text,
  build_type text,
  thread_name text,
  exception_class text not null,
  message text,
  stack_trace text not null,
  is_fatal boolean not null default true,
  -- short trail of recent navigation/actions, for context
  breadcrumbs jsonb not null default '[]'::jsonb,
  constraint crash_reports_message_length_check check (char_length(coalesce(message, '')) <= 2000),
  constraint crash_reports_exception_length_check check (char_length(exception_class) <= 500)
);

comment on table public.crash_reports is
  'Fatal crash reports from the student and staff apps. Raw rows are purged after 30 days; see crash_rollups_monthly for long-term counts.';

create index crash_reports_received_at_idx on public.crash_reports (received_at desc);
create index crash_reports_app_received_at_idx on public.crash_reports (app, received_at desc);
create index crash_reports_exception_idx on public.crash_reports (exception_class, received_at desc);
-- Supports the ingest rate-limit lookup.
create index crash_reports_fingerprint_recent_idx
  on public.crash_reports (device_fingerprint, received_at desc)
  where device_fingerprint is not null;

-- ===========================================================================
-- 2. Long-term rollups
-- ===========================================================================
-- Raw traces are worthless once the bug is fixed, but "how often did this crash"
-- stays useful. Rows here survive the purge and carry no student identifiers.
create table public.crash_rollups_monthly (
  month date not null,
  app text not null,
  exception_class text not null,
  occurrences integer not null default 0,
  affected_users integer not null default 0,
  first_seen timestamptz not null,
  last_seen timestamptz not null,
  primary key (month, app, exception_class)
);

comment on table public.crash_rollups_monthly is
  'Monthly crash counts, populated before raw rows are purged. No student identifiers.';

-- ===========================================================================
-- 3. Rollup + purge
-- ===========================================================================
create function private.rollup_and_purge_crash_reports()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_cutoff timestamptz := now() - make_interval(days => 30);
begin
  insert into public.crash_rollups_monthly (
    month, app, exception_class, occurrences, affected_users, first_seen, last_seen
  )
  select
    date_trunc('month', occurred_at)::date,
    app,
    exception_class,
    count(*),
    count(distinct coalesce(user_id::text, device_fingerprint)),
    min(occurred_at),
    max(occurred_at)
  from public.crash_reports
  where received_at < v_cutoff
  group by 1, 2, 3
  on conflict (month, app, exception_class) do update
    set occurrences = public.crash_rollups_monthly.occurrences + excluded.occurrences,
        affected_users = greatest(
          public.crash_rollups_monthly.affected_users,
          excluded.affected_users
        ),
        first_seen = least(public.crash_rollups_monthly.first_seen, excluded.first_seen),
        last_seen = greatest(public.crash_rollups_monthly.last_seen, excluded.last_seen);

  delete from public.crash_reports where received_at < v_cutoff;
end;
$$;

revoke all on function private.rollup_and_purge_crash_reports() from public, anon, authenticated;

-- ===========================================================================
-- 4. Row ceiling
-- ===========================================================================
-- Last line of defence. If ingest is abused faster than the age purge removes rows,
-- the oldest are discarded so the table cannot exhaust project storage.
create function private.enforce_crash_report_ceiling()
returns void
language sql
security definer
set search_path = ''
as $$
  delete from public.crash_reports
  where id in (
    select id from public.crash_reports
    order by received_at asc
    limit greatest(0, (select count(*) from public.crash_reports) - 5000)
  );
$$;

revoke all on function private.enforce_crash_report_ceiling() from public, anon, authenticated;

-- ===========================================================================
-- 5. Public ingest endpoint
-- ===========================================================================
-- Callable by `anon` on purpose: the session is frequently already gone when a crash
-- is observed. Every text field is truncated so a caller cannot use this to store
-- arbitrarily large payloads.
create function public.report_crash(
  p_app text,
  p_occurred_at timestamptz,
  p_exception_class text,
  p_stack_trace text,
  p_message text default null,
  p_user_id uuid default null,
  p_user_label text default null,
  p_device_fingerprint text default null,
  p_device_manufacturer text default null,
  p_device_model text default null,
  p_os_version text default null,
  p_sdk_int integer default null,
  p_app_version text default null,
  p_build_type text default null,
  p_thread_name text default null,
  p_is_fatal boolean default true,
  p_breadcrumbs jsonb default '[]'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_fingerprint text := left(coalesce(p_device_fingerprint, ''), 128);
  v_recent integer;
  v_id uuid;
  v_accepted boolean := true;
begin
  if p_app is null or p_app not in ('student', 'staff') then
    return jsonb_build_object('accepted', false, 'reason', 'invalid_app');
  end if;

  if coalesce(btrim(p_exception_class), '') = '' then
    return jsonb_build_object('accepted', false, 'reason', 'invalid_exception');
  end if;

  if coalesce(btrim(p_stack_trace), '') = '' then
    return jsonb_build_object('accepted', false, 'reason', 'invalid_stack_trace');
  end if;

  -- Defence 1: per-install hourly rate limit.
  if v_fingerprint <> '' then
    select count(*) into v_recent
    from public.crash_reports
    where device_fingerprint = v_fingerprint
      and received_at > now() - interval '1 hour';

    if v_recent >= 10 then
      return jsonb_build_object('accepted', false, 'reason', 'rate_limited');
    end if;
  end if;

  -- user_id is best effort and may reference a profile that no longer exists.
  insert into public.crash_reports (
    app, occurred_at, user_id, user_label, device_fingerprint,
    device_manufacturer, device_model, os_version, sdk_int,
    app_version, build_type, thread_name, exception_class, message,
    stack_trace, is_fatal, breadcrumbs
  )
  values (
    p_app,
    coalesce(p_occurred_at, now()),
    p_user_id,
    left(p_user_label, 120),
    nullif(v_fingerprint, ''),
    left(p_device_manufacturer, 80),
    left(p_device_model, 120),
    left(p_os_version, 40),
    p_sdk_int,
    left(p_app_version, 40),
    left(p_build_type, 20),
    left(p_thread_name, 120),
    left(p_exception_class, 500),
    left(p_message, 2000),
    left(p_stack_trace, 16000),
    coalesce(p_is_fatal, true),
    -- Bound the breadcrumb trail so it cannot be used as a bulk store.
    case
      when jsonb_typeof(p_breadcrumbs) = 'array'
        and jsonb_array_length(p_breadcrumbs) <= 50 then p_breadcrumbs
      else '[]'::jsonb
    end
  )
  returning id into v_id;

  -- Defence 2: absolute ceiling.
  perform private.enforce_crash_report_ceiling();

  -- Defence 3: age purge, run opportunistically so it still happens when the
  -- scheduler is unavailable. One call in fifty keeps this off the hot path.
  if floor(random() * 50)::integer = 0 then
    perform private.rollup_and_purge_crash_reports();
  end if;

  return jsonb_build_object('accepted', v_accepted, 'id', v_id);
end;
$$;

revoke all on function public.report_crash(
  p_app text, p_occurred_at timestamptz, p_exception_class text, p_stack_trace text,
  p_message text, p_user_id uuid, p_user_label text, p_device_fingerprint text,
  p_device_manufacturer text, p_device_model text, p_os_version text, p_sdk_int integer,
  p_app_version text, p_build_type text, p_thread_name text, p_is_fatal boolean,
  p_breadcrumbs jsonb
) from public;

grant execute on function public.report_crash(
  p_app text, p_occurred_at timestamptz, p_exception_class text, p_stack_trace text,
  p_message text, p_user_id uuid, p_user_label text, p_device_fingerprint text,
  p_device_manufacturer text, p_device_model text, p_os_version text, p_sdk_int integer,
  p_app_version text, p_build_type text, p_thread_name text, p_is_fatal boolean,
  p_breadcrumbs jsonb
) to anon, authenticated;

-- ===========================================================================
-- 6. Row level security: writes only through the function above
-- ===========================================================================
alter table public.crash_reports enable row level security;
alter table public.crash_rollups_monthly enable row level security;

-- Reads are admin only. Crash reports carry device detail and stack traces from a
-- system holding student records, so the audience is deliberately narrow. No client
-- policy for insert/update/delete exists for any role: the SECURITY DEFINER function
-- above is the only write path, and direct writes are refused even for anon.
create policy crash_reports_read_admin on public.crash_reports
  for select to authenticated
  using (private.is_admin());

create policy crash_rollups_read_admin on public.crash_rollups_monthly
  for select to authenticated
  using (private.is_admin());

-- ===========================================================================
-- 7. Reporting views
-- ===========================================================================
-- Convenience for reading reports without writing ad-hoc aggregation queries.
create view public.crash_recent
with (security_invoker = true) as
select
  id,
  app,
  occurred_at,
  received_at,
  user_label,
  device_manufacturer,
  device_model,
  os_version,
  app_version,
  build_type,
  exception_class,
  message,
  left(stack_trace, 4000) as stack_trace_head,
  is_fatal
from public.crash_reports
order by received_at desc;

create view public.crash_top_offenders
with (security_invoker = true) as
select
  app,
  exception_class,
  count(*)::integer as occurrences,
  count(distinct coalesce(user_id::text, device_fingerprint))::integer as affected_installs,
  max(occurred_at) as last_seen
from public.crash_reports
group by app, exception_class
order by occurrences desc;

create view public.crash_daily_counts
with (security_invoker = true) as
select
  app,
  (occurred_at at time zone 'utc')::date as day,
  count(*)::integer as crashes
from public.crash_reports
group by 1, 2
order by day desc;

create view public.crash_monthly_rollups
with (security_invoker = true) as
select * from public.crash_rollups_monthly order by month desc, occurrences desc;

grant select on public.crash_recent, public.crash_top_offenders,
                public.crash_daily_counts, public.crash_monthly_rollups
  to authenticated;