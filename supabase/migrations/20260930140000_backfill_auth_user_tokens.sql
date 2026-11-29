-- Migration: 20260930140000_backfill_auth_user_tokens.sql
--
-- GoTrue's password grant scans auth.users columns into Go strings and fails
-- whenever one is NULL, surfacing as HTTP 500 on
-- POST /auth/v1/token?grant_type=password. Observed messages, in the order they
-- appear:
--
--   error finding user: sql: Scan error on column index 3, name
--   "confirmation_token": converting NULL to string is unsupported
--
--   error finding user: sql: Scan error on column index 8, name
--   "email_change": converting NULL to string is unsupported
--
-- The columns that have NO default and are therefore NULL for rows inserted
-- without them are:
--
--   confirmation_token, recovery_token, email_change_token_new, email_change
--
-- (the remaining token columns default to '' already). auth.users.phone is NULL
-- for every row including healthy ones, so GoTrue reads it as nullable and it
-- must be left alone.
--
-- The roster seed and the academic-year seed insert auth.users rows without
-- supplying these, so every account created that way cannot log in. Healthy rows
-- already hold the empty string, so writing '' is both the fix and a no-op for
-- working accounts. This file is idempotent.

update auth.users
set confirmation_token     = '',
    recovery_token         = '',
    email_change_token_new = '',
    email_change           = ''
where confirmation_token is null
   or recovery_token is null
   or email_change_token_new is null
   or email_change is null;
