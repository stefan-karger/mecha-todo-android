# 07: Inline editing of a task

**What to build:** The user edits a task's text inline in any section. Save, IME Done or hardware Enter saves it; Cancel or Escape discards the change. Losing focus never saves or discards.

**Blocked by:** 03 (Add a task into Active or Standby)

**Status:** done

- [x] Only one editor is open at a time. Save validates with the same text rules and changes only the text and the clamped updatedAt (IDEA sections 3.2 and 4).
- [x] Enter and Done are composition-aware: an Enter that commits composed characters does not save. Escape cancels.
- [x] For changed text, Back first dismisses the keyboard. A second Back, opening another editor, or completing the edited task asks Save, Discard or Keep editing. Save continues the action only after it succeeds (IDEA section 9). Ticket 08 adds the same guard for deletion.
- [x] Opening Settings or collapsing a section keeps the editor.
- [x] Editing a missing task shows "The list changed. Reload to continue." and never recreates the task.
- [x] Complete, Reopen, Edit and Delete have task-specific accessible names; the edit trigger announces its action.
- [x] Compose tests cover each guard path with unchanged and changed text.

## Comments

2026-12-01: Done. Tapping a task's text opens the one inline editor (accessible action "Edit {task}"); the completion checkbox stays in the row while editing, like Web V1. Save, IME Done and hardware Enter outside composition save; Cancel and Escape discard; focus loss does nothing. A changed editor asks Save / Discard / Keep editing before another editor opens, before the edited task is completed, and on Back after the keyboard is closed; Save continues only after success. Unchanged editors close without asking. Web V1 shows no feedback after a successful save, and neither does Android. Missing targets report "The list changed. Reload to continue." Tests: EditTodoTest (normalized text, only text and clamped update time change, completed task keeps award, last write wins) and InlineEditTest (Done saves, Escape, no guard when unchanged, guard before another editor, Save then complete, empty error). 49/49 device tests.
