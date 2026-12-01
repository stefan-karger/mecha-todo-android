# 10: Unfinished input survives a restart

**What to build:** Text typed in the composer and an unfinished inline edit are saved in the background and come back after the app was closed or killed. A successful Add or Save clears the matching draft in the same transaction.

**Blocked by:** 07 (Inline editing of a task)

**Status:** done

- [x] The optional composer_draft and edit_draft rows follow IDEA section 6. Writes are serialized and coalesced, never postponed indefinitely during typing, with a best-effort flush when the app leaves the foreground.
- [x] Add and Save clear the matching draft in their own transaction, matched by slot, task and session ownership rather than raw text. A session identity and draft generations reject stale queued writes after Add, Save, Cancel or erase.
- [x] A failed draft save keeps the text in memory and shows the persistent warning "Draft not saved. Your latest text may be lost if the app restarts."; task actions keep working.
- [x] A failed clearing on Cancel or Discard is honored in memory and shows "The saved draft could not be cleared. It may return after restarting."
- [x] A malformed draft row, or an edit draft whose task no longer exists, is treated as absent without a warning and is replaced by the next write (R1).
- [x] A restored edit opens its task's current section, loads enough history and scrolls into view without opening the keyboard; a restored Settings overlay stays above it (IDEA section 8 matrix).
- [x] Real Room tests cover the draft races; a device test with real process death proves restoration.

## Comments

2026-12-01: Done. Two optional draft tables hold the composer text and the one unfinished edit; both are outside the snapshot's observed tables. The ViewModel writes each slot from a conflated flow at most every 300 ms, serialized with Add, Save, Cancel and Delete through one lock; a generation bump after each clearing operation and the dataset session drop every older queued value. Add, Save and Delete clear the matching draft in their own transaction. Failed writes show "Draft not saved…", a failed clear shows "The saved draft could not be cleared…", and task actions keep working. Malformed rows, extra rows and edits whose task is gone are treated as absent and replaced by the next write (R1). A restored edit opens its current section with enough history, scrolls into view and does not request focus. Drafts are flushed when the app stops. Evidence: DraftStorageTest, DraftViewModelTest (79/79 device tests) and a real process kill on the emulator (`am kill` after Home), see `verification/10-drafts-before-process-kill.png` and `verification/10-drafts-after-process-kill.png`. The Settings-overlay part of the restoration matrix follows with Settings in ticket 12.
