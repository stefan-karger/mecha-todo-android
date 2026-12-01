# 08: Delete and Undo

**What to build:** Deleting a task removes it at once and keeps its XP. A clearly labelled Undo stays available for 5 seconds, longer if the accessibility timeout asks for it, and restores the exact task.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** done

- [x] The delete transaction follows IDEA section 6: the award is kept, promotion runs only if the deleted task was Active, and a matching edit draft is cleared once drafts exist.
- [x] Feedback shows "TASK DELETED" or "TASK DELETED · XP RETAINED". The Undo control is separate from ordinary feedback, shows "Undo" and has the accessible name "Undo delete of {task}"; German has approved equivalents.
- [x] One `elapsedRealtime` deadline: a 5,000 ms base passed through the recommended accessibility timeout. It starts when the committed deletion becomes an offer, even in the background. Rotation keeps it, background time counts, and an expired offer is never shown (IDEA section 8).
- [x] Only the newest successful deletion in commit order offers Undo; a failed deletion does not replace the offer; ordinary feedback cannot hide or extend it.
- [x] Undo restores status, both orders and timestamps exactly, never creates an award and never reverses promotions. The offer is consumed before restoring. A conflict shows "The list changed. Reload to continue."
- [x] Deleting the task being edited triggers the changed-edit guard from ticket 07.
- [x] Clock-controlled tests cover expiry, out-of-order results and a tap accepted before the deadline that waits for the database.

## Comments

2026-12-01: Done. Delete commits at once, keeps the award and XP, and promotes only after an Active deletion. Undo restores the exact record (status, both orders, timestamps), never creates an award and never reverses promotions; snapshots from another dataset session or with a taken ID or order are rejected. The ViewModel keeps one offer with an `elapsedRealtime` deadline of 5,000 ms passed through `AccessibilityManager.getRecommendedTimeoutMillis` (API 29+); a commit sequence from the repository keeps the newest deletion; a failed deletion keeps the existing offer; the expiry is re-checked on every start; Retry discards the offer. The Undo row names the deleted task and sits apart from ordinary feedback. The matching edit draft is cleared on delete once drafts exist (ticket 10). Tests: DeleteTodoTest, UndoTest (deadline with an injected accessibility timeout, expiry, replacement, retry) and two UI flows; 63/63 device tests.
