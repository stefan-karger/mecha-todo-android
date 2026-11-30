# 11: Startup validation, load failures and local-data erasure

**What to build:** Before the task screen appears, the app checks every stored value and relationship. A problem or a failed read shows LocalDataProblem with Retry and a confirmed "Erase local data". Erasure works for a healthy and for an unreadable database.

**Blocked by:** 08 (Delete and Undo), 10 (Unfinished input survives a restart)

**Status:** ready-for-agent

- [ ] Startup checks raw SQLite storage classes before typed mapping or aggregates, then validates every authoritative record with streaming reads, runs `quick_check`, and checks uniqueness and cross-record rules (IDEA sections 6 and 7).
- [ ] A malformed authoritative record anywhere, including beyond the first page, blocks Ready. Nothing is repaired, skipped or recreated.
- [ ] A failed read after a committed change shows "Task saved. Reload the lists."; any other failed read shows "Tasks could not be loaded. Retry." Retry re-reads first and reopens only when needed (R3).
- [ ] A healthy erase clears all five tables and inserts fresh metadata in one transaction. A new dataset session invalidates Undo, feedback, editors and queued draft writes. The app returns to level 0 with the first rank and shows "LOCAL DATA ERASED".
- [ ] Erasing an unreadable file closes all handles and deletes exactly the configured database and its sidecar files, then recreates the database. Failure shows "Erasing did not finish. Retry."
- [ ] The confirmation text and every erase outcome use the approved copy; an unsupported clock is rejected before anything is deleted.
- [ ] A newer schema or rules version shows "This data needs a newer version of MECHA//TODO. Update the app, then retry." and preserves the file.
- [ ] File-backed fixtures cover each failure category, and a test-only migration proves rollback and preservation.
