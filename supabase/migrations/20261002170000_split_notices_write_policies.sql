-- Migration: 20261002170000_split_notices_write_policies.sql
--
-- Replaces the single `FOR ALL` policy on public.notices with one policy per command.
--
-- Nothing is loosened. The WITH CHECK expression is carried over verbatim to INSERT
-- and UPDATE, and the USING expression is carried over verbatim to UPDATE and DELETE,
-- so every command is authorised by exactly the rule that applied before. The point is
-- explicitness: `FOR ALL` hides three different authorisations behind one name, and a
-- future change to one command can silently alter the others.
--
-- This was written while chasing a separate failure, the staff app's
-- `insert { select() }` being rejected with
--
--   403 42501 new row violates row-level security policy for table "notices"
--
-- and it was worth ruling out that `FOR ALL` was the cause. It was not: the rejection
-- still happens with these split policies. The cause is that `Prefer:
-- return=representation` is refused on this table, while the same insert with no Prefer
-- header or with return=minimal succeeds. The client works around that instead of
-- asking for the inserted row. The split is kept because it is clearer, not because it
-- fixed anything.

drop policy if exists notices_publish_authorized on public.notices;

create policy notices_insert_authorized
  on public.notices
  for insert
  to authenticated
  with check (
    private.is_admin()
    or (
      (target_class_id is not null)
      and (target_shift_id is not null)
      and private.staff_has_any_assignment(target_class_id, target_shift_id, null)
    )
  );

create policy notices_update_authorized
  on public.notices
  for update
  to authenticated
  using (private.can_publish_notice(id))
  with check (
    private.is_admin()
    or (
      (target_class_id is not null)
      and (target_shift_id is not null)
      and private.staff_has_any_assignment(target_class_id, target_shift_id, null)
    )
  );

create policy notices_delete_authorized
  on public.notices
  for delete
  to authenticated
  using (private.can_publish_notice(id));
