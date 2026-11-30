# 10: Unfinished input survives a restart

**What to build:** Text typed in the composer and an unfinished inline edit are saved in the background and come back after the app was closed or killed. A successful Add or Save clears the matching draft in the same transaction.

**Blocked by:** 07 (Inline editing of a task)

**Status:** ready-for-agent

- [ ] The optional composer_draft and edit_draft rows follow IDEA section 6. Writes are serialized and coalesced, never postponed indefinitely during typing, with a best-effort flush when the app leaves the foreground.
- [ ] Add and Save clear the matching draft in their own transaction, matched by slot, task and session ownership rather than raw text. A session identity and draft generations reject stale queued writes after Add, Save, Cancel or erase.
- [ ] A failed draft save keeps the text in memory and shows the persistent warning "Draft not saved. Your latest text may be lost if the app restarts."; task actions keep working.
- [ ] A failed clearing on Cancel or Discard is honored in memory and shows "The saved draft could not be cleared. It may return after restarting."
- [ ] A malformed draft row, or an edit draft whose task no longer exists, is treated as absent without a warning and is replaced by the next write (R1).
- [ ] A restored edit opens its task's current section, loads enough history and scrolls into view without opening the keyboard; a restored Settings overlay stays above it (IDEA section 8 matrix).
- [ ] Real Room tests cover the draft races; a device test with real process death proves restoration.
