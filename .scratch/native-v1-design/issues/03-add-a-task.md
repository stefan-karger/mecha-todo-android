# 03: Add a task into Active or Standby

**What to build:** The user types a task in the composer and adds it. It lands in Active while Active is below capacity and in Standby otherwise. The screen shows the Active, Standby and Completed sections with counts, disclosures and empty states.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** ready-for-agent

- [ ] Text normalization follows IDEA section 3.1 exactly: the ECMAScript whitespace set, code-point counting, 1 through 280 code points, no truncation, invalid input kept for correction.
- [ ] Validation shows "Enter a task." and "Task must be 280 characters or fewer.", plus approved German translations.
- [ ] JVM parity tests cover the todo-text behaviors from the Web reference, including U+0085 and U+200B, emoji, combining marks and the 0/1/280/281 boundaries.
- [ ] Add runs in one write transaction (IDEA section 6, Add row, without the draft part from ticket 10): creation order from the app_meta counter, an opaque UUID, and placement by `min(8 + floor(level / 5), 16)`.
- [ ] Active starts open, Standby and Completed start closed; headers show counts, Active shows "{count} / {capacity}"; the three empty-state texts appear in English and German.
- [ ] Feedback shows "Task added." for Active and "ADDED TO STANDBY" for Standby, in both languages.
- [ ] A successful touch Add hides the software keyboard; hardware-keyboard entry keeps focus; failures keep the input (IDEA section 9).
- [ ] A Compose test adds nine tasks and finds the ninth in Standby.
