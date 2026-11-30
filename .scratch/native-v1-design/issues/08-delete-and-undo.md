# 08: Delete and Undo

**What to build:** Deleting a task removes it at once and keeps its XP. A clearly labelled Undo stays available for 5 seconds, longer if the accessibility timeout asks for it, and restores the exact task.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** ready-for-agent

- [ ] The delete transaction follows IDEA section 6: the award is kept, promotion runs only if the deleted task was Active, and a matching edit draft is cleared once drafts exist.
- [ ] Feedback shows "TASK DELETED" or "TASK DELETED · XP RETAINED". The Undo control is separate from ordinary feedback, shows "Undo" and has the accessible name "Undo delete of {task}"; German has approved equivalents.
- [ ] One `elapsedRealtime` deadline: a 5,000 ms base passed through the recommended accessibility timeout. It starts when the committed deletion becomes an offer, even in the background. Rotation keeps it, background time counts, and an expired offer is never shown (IDEA section 8).
- [ ] Only the newest successful deletion in commit order offers Undo; a failed deletion does not replace the offer; ordinary feedback cannot hide or extend it.
- [ ] Undo restores status, both orders and timestamps exactly, never creates an award and never reverses promotions. The offer is consumed before restoring. A conflict shows "The list changed. Reload to continue."
- [ ] Deleting the task being edited triggers the changed-edit guard from ticket 07.
- [ ] Clock-controlled tests cover expiry, out-of-order results and a tap accepted before the deadline that waits for the database.
