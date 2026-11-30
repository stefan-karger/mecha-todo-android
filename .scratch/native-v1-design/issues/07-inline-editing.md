# 07: Inline editing of a task

**What to build:** The user edits a task's text inline in any section. Save, IME Done or hardware Enter saves it; Cancel or Escape discards the change. Losing focus never saves or discards.

**Blocked by:** 03 (Add a task into Active or Standby)

**Status:** ready-for-agent

- [ ] Only one editor is open at a time. Save validates with the same text rules and changes only the text and the clamped updatedAt (IDEA sections 3.2 and 4).
- [ ] Enter and Done are composition-aware: an Enter that commits composed characters does not save. Escape cancels.
- [ ] For changed text, Back first dismisses the keyboard. A second Back, opening another editor, or completing the edited task asks Save, Discard or Keep editing. Save continues the action only after it succeeds (IDEA section 9). Ticket 08 adds the same guard for deletion.
- [ ] Opening Settings or collapsing a section keeps the editor.
- [ ] Editing a missing task shows "The list changed. Reload to continue." and never recreates the task.
- [ ] Complete, Reopen, Edit and Delete have task-specific accessible names; the edit trigger announces its action.
- [ ] Compose tests cover each guard path with unchanged and changed text.
