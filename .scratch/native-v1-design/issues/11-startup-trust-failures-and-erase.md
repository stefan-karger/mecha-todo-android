# 11: Startup validation, load failures and local-data erasure

**What to build:** Before the task screen appears, the app checks every stored value and relationship. A problem or a failed read shows LocalDataProblem with Retry and a confirmed "Erase local data". Erasure works for a healthy and for an unreadable database.

**Blocked by:** 08 (Delete and Undo), 10 (Unfinished input survives a restart)

**Status:** done

- [x] Startup checks raw SQLite storage classes before typed mapping or aggregates, then validates every authoritative record with streaming reads, runs `quick_check`, and checks uniqueness and cross-record rules (IDEA sections 6 and 7).
- [x] A malformed authoritative record anywhere, including beyond the first page, blocks Ready. Nothing is repaired, skipped or recreated.
- [x] A failed read after a committed change shows "Task saved. Reload the lists."; any other failed read shows "Tasks could not be loaded. Retry." Retry re-reads first and reopens only when needed (R3).
- [x] A healthy erase clears all five tables and inserts fresh metadata in one transaction. A new dataset session invalidates Undo, feedback, editors and queued draft writes. The app returns to level 0 with the first rank and shows "LOCAL DATA ERASED".
- [x] Erasing an unreadable file closes all handles and deletes exactly the configured database and its sidecar files, then recreates the database. Failure shows "Erasing did not finish. Retry."
- [x] The confirmation text and every erase outcome use the approved copy; an unsupported clock is rejected before anything is deleted.
- [x] A newer schema or rules version shows "This data needs a newer version of MECHA//TODO. Update the app, then retry." and preserves the file.
- [x] File-backed fixtures cover each failure category, and a test-only migration proves rollback and preservation.

## Comments

2026-12-01: Done. Startup checks raw storage classes and every rule from Web V1 `schemas.ts` (normalized text, status/completion fields, safe integers, update after creation, award components, link only at ordinal 1, combo matching the ordinal, exact total, strict day keys, rules version, safe Lifetime XP), uniqueness and the Completed-to-award relation, in one transaction with streaming cursors. Counters that fell behind are raised; nothing else is repaired. A newer schema (header user_version) or newer rules version shows "This data needs a newer version…" without an erase button. A failed read shows "Task saved. Reload the lists." after a commit, otherwise "Tasks could not be loaded. Retry."; Retry reads again on the open connection first, then reopens. Erasure: a healthy dataset is reset in one transaction (new session drops Undo and queued drafts; editors, drafts and disclosures reset; "LOCAL DATA ERASED"); an unreadable file is closed and exactly the database file and its `-journal`, `-wal` and `-shm` sidecars are deleted before a fresh database opens; the clock is checked first. The healthy-erase entry point in Settings arrives with ticket 12; this ticket offers erasure on the problem screen. Tests: StartupValidationTest (12 cases), EraseTest (healthy, clock, unreadable file with an unrelated sibling kept, failing migration rolled back), LocalDataProblemUiTest. 97/97 device tests.
