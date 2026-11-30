# 14: Adaptive layout, insets, IME and accessibility

**What to build:** The task screen works on phones, tablets, foldables and resizable windows, with touch, keyboard, mouse, TalkBack and large text, in English and German.

**Blocked by:** 09 (History paging with consistent snapshots), 10 (Unfinished input survives a restart), 12 (Settings, light and dark appearance, privacy text)

**Status:** ready-for-agent

- [ ] Content is a left-aligned column, centered at about 680 dp on wide windows; no dashboard columns, navigation rail or bottom bar (IDEA section 9).
- [ ] Short windows, landscape with the keyboard and large text let the whole hierarchy scroll so every control stays reachable.
- [ ] Each inset has one owner; the composer sits above the keyboard without doubled navigation padding; gesture and three-button navigation both work.
- [ ] Targets are at least 48 by 48 dp; row actions keep separate semantics; sections expose heading, count and expanded state (IDEA section 10).
- [ ] 200% font scale and enlarged display size work in English and German with 280-code-point tasks and long identities.
- [ ] TalkBack, Switch Access, Tab and Shift-Tab, Enter, Space and Escape work; focus moves to a stable control after a row disappears; feedback is announced politely once.
- [ ] Disabled animations remove the completion hold without changing behavior.
- [ ] Repeated launcher starts return to the one existing window and keep typed input.
