-- LOCAL ONLY. Run after replaying archived crash rows successfully.
--
-- Advances the watermark to the newest row currently present locally, so the next
-- cloud export starts from here instead of re-copying everything.
--
-- Safe to run repeatedly. If nothing new arrived, the timestamp is unchanged.

update public.crash_archive_state
   set archived_through = greatest(
     archived_through,
     coalesce((select max(received_at) from public.crash_reports), archived_through)
   )
 where id = 1;

select archived_through from public.crash_archive_state;