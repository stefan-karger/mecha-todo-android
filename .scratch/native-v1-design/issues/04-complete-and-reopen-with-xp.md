# 04: Complete and reopen tasks with exact-once XP

**What to build:** Checking a task completes it and awards XP once, with base XP, LINK and COMBO. The task moves to Completed, the oldest Standby tasks fill free Active slots, and the HUD level and progress bar update. Unchecking reopens the task into Active and keeps its XP.

**Blocked by:** 03 (Add a task into Active or Standby)

**Status:** ready-for-agent

- [ ] Reward rules V1 and the progression curve follow IDEA sections 3.3 and 3.4: `StrictMath` for log and pow, `roundToLong()`, level inputs bounded at 2^37. Web-generated fixtures cover the threshold table, every ordinal from 1 to 25, LINK, gap-aware maximum ordinals and the maximum supported Lifetime XP.
- [ ] Day keys and clocks follow IDEA section 4: instant and zone sampled inside the write transaction, `LocalDate.minusDays(1)` for yesterday, an unsupported clock rejected without data change, updatedAt clamped.
- [ ] The completion_awards table uses abort-on-conflict inserts, has no foreign key to todos, and keeps awards immutable.
- [ ] Completion accepts the desired state. Repeating a completion shows "TASK COMPLETE · ALREADY CREDITED". Repeating a reopen changes nothing. Re-completing gets a new completion order without a second award.
- [ ] Every changed completion promotes the oldest Standby tasks using the capacity after the award, including when the completed task was in Standby (Q6).
- [ ] Completed sorts by completion order, newest first; reopening goes to Active even above capacity, with "TASK REOPENED · XP RETAINED".
- [ ] The HUD shows LV with at least three digits and current/span XP with native progress semantics. Completion feedback follows the copy inventory, with before/after values from the committing transaction.
- [ ] The row shows an immediate pending check without optimistic XP, counts or promotion (IDEA section 9).
- [ ] File-backed tests prove exactly one award under repeated and concurrent requests.
