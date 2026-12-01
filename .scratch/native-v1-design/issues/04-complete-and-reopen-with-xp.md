# 04: Complete and reopen tasks with exact-once XP

**What to build:** Checking a task completes it and awards XP once, with base XP, LINK and COMBO. The task moves to Completed, the oldest Standby tasks fill free Active slots, and the HUD level and progress bar update. Unchecking reopens the task into Active and keeps its XP.

**Blocked by:** 03 (Add a task into Active or Standby)

**Status:** done

- [x] Reward rules V1 and the progression curve follow IDEA sections 3.3 and 3.4: `StrictMath` for log and pow, `roundToLong()`, level inputs bounded at 2^37. Web-generated fixtures cover the threshold table, every ordinal from 1 to 25, LINK, gap-aware maximum ordinals and the maximum supported Lifetime XP.
- [x] Day keys and clocks follow IDEA section 4: instant and zone sampled inside the write transaction, `LocalDate.minusDays(1)` for yesterday, an unsupported clock rejected without data change, updatedAt clamped.
- [x] The completion_awards table uses abort-on-conflict inserts, has no foreign key to todos, and keeps awards immutable.
- [x] Completion accepts the desired state. Repeating a completion shows "TASK COMPLETE · ALREADY CREDITED". Repeating a reopen changes nothing. Re-completing gets a new completion order without a second award.
- [x] Every changed completion promotes the oldest Standby tasks using the capacity after the award, including when the completed task was in Standby (Q6).
- [x] Completed sorts by completion order, newest first; reopening goes to Active even above capacity, with "TASK REOPENED · XP RETAINED".
- [x] The HUD shows LV with at least three digits and current/span XP with native progress semantics. Completion feedback follows the copy inventory, with before/after values from the committing transaction.
- [x] The row shows an immediate pending check without optimistic XP, counts or promotion (IDEA section 9).
- [x] File-backed tests prove exactly one award under repeated and concurrent requests.

## Comments

2026-12-01: Done, with one correction to the spec. The ticket asked for `StrictMath`; measured against the Web fixture (1,086 thresholds from `app/src/test/fixtures/progression-v1.mjs`), `StrictMath.pow` was one unit off at levels 2^36 and 115,101,208,234, while `Math.pow` matched every value on the JVM and on Android 16 ART. The code uses `Math`, IDEA section 3.4 is updated, and the fixture runs both as a unit test and on the device. The 240 ms completion hold is implemented by holding the next snapshot while a changed row shows its pending check; it is 0 when the system animator scale is 0. Rank and designation feedback come with ticket 05. Evidence: 31/31 device tests, stable over two consecutive runs.
