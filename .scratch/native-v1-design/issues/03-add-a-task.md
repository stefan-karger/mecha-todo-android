# 03: Add a task into Active or Standby

**What to build:** The user types a task in the composer and adds it. It lands in Active while Active is below capacity and in Standby otherwise. The screen shows the Active, Standby and Completed sections with counts, disclosures and empty states.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** done

- [x] Text normalization follows IDEA section 3.1 exactly: the ECMAScript whitespace set, code-point counting, 1 through 280 code points, no truncation, invalid input kept for correction.
- [x] Validation shows "Enter a task." and "Task must be 280 characters or fewer.", plus approved German translations.
- [x] JVM parity tests cover the todo-text behaviors from the Web reference, including U+0085 and U+200B, emoji, combining marks and the 0/1/280/281 boundaries.
- [x] Add runs in one write transaction (IDEA section 6, Add row, without the draft part from ticket 10): creation order from the app_meta counter, an opaque UUID, and placement by `min(8 + floor(level / 5), 16)`.
- [x] Active starts open, Standby and Completed start closed; headers show counts, Active shows "{count} / {capacity}"; the three empty-state texts appear in English and German.
- [x] Feedback shows "Task added." for Active and "ADDED TO STANDBY" for Standby, in both languages.
- [x] A successful touch Add hides the software keyboard; hardware-keyboard entry keeps focus; failures keep the input (IDEA section 9).
- [x] A Compose test adds nine tasks and finds the ninth in Standby.

## Comments

2026-12-01: Done. Text rules, capacity, Add transaction and the three sections are in place, with JVM parity tests for normalization and capacity, file-backed repository tests, and Compose tests for nine adds and the empty validation. The capacity uses level 0 until ticket 04 adds XP. The keyboard rule is implemented (touch Add and IME Done hide the keyboard; a hardware Enter outside composition adds and keeps focus) but only checked by hand; the physical-keyboard check belongs to ticket 14/16. Lists are read in one transaction per change; ticket 09 adds the 20-row history limits. German strings are drafts.
