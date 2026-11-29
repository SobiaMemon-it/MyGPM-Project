-- Migration: 20261002160000_grant_drive_url_validator_execute.sql
--
-- Fix: CHECK constraints on Drive-link columns call
-- is_valid_google_drive_viewer_url(text), but EXECUTE on that function was only
-- granted to service_role. PostgreSQL does not guarantee short-circuit evaluation
-- of `drive_url IS NULL OR validator(drive_url)`, so the function ran on every
-- insert and any teacher or CR received:
--
--   403 permission denied for function is_valid_google_drive_viewer_url
--
-- This blocked writes to four tables, including all notice posting:
--   notices, resources, assignments, previous_papers
--
-- The function is IMMUTABLE, takes a single text argument and only validates a
-- URL, so the check itself is safe to run as the caller. Two changes are needed:
--
--   1. The function sits in `public`, which is the schema PostgREST exposes as
--      RPC. Its missing EXECUTE grant is the only thing currently keeping it
--      unreachable, so granting EXECUTE there would quietly publish it as a
--      callable endpoint. Moving it to `private` matches the other security
--      helpers and keeps it off the API surface. Existing CHECK constraints
--      reference the function by OID, so they keep working unchanged.
--   2. Grant EXECUTE to `authenticated`, which is what the constraints need in
--      order to be evaluable by the inserting teacher or CR.

alter function public.is_valid_google_drive_viewer_url(text) set schema private;

grant execute on function private.is_valid_google_drive_viewer_url(text) to authenticated;

-- anon has no business validating or inserting links; keep it locked out in case
-- a broader grant is added later.
revoke execute on function private.is_valid_google_drive_viewer_url(text) from anon;
