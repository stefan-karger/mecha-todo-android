# 14: Adaptive layout, insets, IME and accessibility

**What to build:** The task screen works on phones, tablets, foldables and resizable windows, with touch, keyboard, mouse, TalkBack and large text, in English and German.

**Blocked by:** 09 (History paging with consistent snapshots), 10 (Unfinished input survives a restart), 12 (Settings, light and dark appearance, privacy text)

**Status:** done (TalkBack and Switch Access walkthrough carried over to ticket 16)

- [x] Content is a left-aligned column, centered at about 680 dp on wide windows; no dashboard columns, navigation rail or bottom bar (IDEA section 9).
- [x] Short windows, landscape with the keyboard and large text let the whole hierarchy scroll so every control stays reachable.
- [x] Each inset has one owner; the composer sits above the keyboard without doubled navigation padding; gesture and three-button navigation both work.
- [x] Targets are at least 48 by 48 dp; row actions keep separate semantics; sections expose heading, count and expanded state (IDEA section 10).
- [x] 200% font scale and enlarged display size work in English and German with 280-code-point tasks and long identities.
- [~] TalkBack, Switch Access, Tab and Shift-Tab, Enter, Space and Escape work; focus moves to a stable control after a row disappears; feedback is announced politely once.
- [x] Disabled animations remove the completion hold without changing behavior.
- [x] Repeated launcher starts return to the one existing window and keep typed input.

## Comments

2026-12-01: Done on emulators; the screen-reader part follows on the physical device.
- **Layout:** the content is one left-aligned column, capped at 680 dp and centered (`verification/14-tablet-centered.png`). There are no extra columns, rail or bottom bar.
- **Short windows and large text:** when the window is lower than 480 dp × font scale, HUD and composer join the single task list. That happens in landscape on a phone and at 200% font. The mode is measured without the keyboard, so typing never switches the layout (`14-landscape-single-scroll.png`, `14-landscape-ime.png`, `14-font200-de-*.png`).
- **Narrow, large text:** Add moves below the field, and Settings rows put the label above the value.
- **Insets:** the Scaffold owns system bars and display cutouts; the screen adds the keyboard inset once. Checked with gesture navigation (Pixel 8, Fold, Tablet) and three-button navigation (API 26 and 31).
- **Focus:** when a focused row leaves its section (completed, reopened or deleted), focus moves to that section's header. FocusTest covers this with keyboard Enter.
- **Already in place:** Escape, Enter and IME Done in the editor (InlineEditTest); the disabled-animation hold (TodoViewModel reads ANIMATOR_DURATION_SCALE); polite live regions for feedback.
- **One window:** `launchMode="singleTask"`. Launcher and shell starts return to the one existing window with typed input kept. A plain shell start had previously created a second instance.
- **Tests:** two tests were made independent of device speed. SettingsUiTest raises the system "time to take action" setting, and the Back step allows for an open keyboard.
- **Device suite:** 103/103 on Pixel_8, Tablet_36 and Fold_36. The suite assumes the default font size; 200% was checked by hand.
- **Open, ticket 16:** TalkBack, Switch Access and Tab / Shift-Tab order on the physical device.
