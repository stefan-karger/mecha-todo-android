# 13: Launcher icon and system splash

**What to build:** The launcher shows the approved MECHA//TODO adaptive icon and label. A cold start shows the system splash with the helmet on the light or dark background that matches the app.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** ready-for-agent

- [ ] The approved launcher resources from `docs/assets/appicon/` replace every template icon reference, including roundIcon; Android 13 and later get the monochrome layer; the asset verification script passes.
- [ ] The launcher label is MECHA//TODO.
- [ ] The system splash is installed before `super.onCreate` with the prepared starting theme, on #F5F1F8 in light mode and #09070D in dark mode; the normal window and first Compose frame match.
- [ ] No keep-on-screen condition waits on disk or a timer; slow startup shows the Opening screen instead.
- [ ] Cold and warm starts are checked on API 26, 31 and 37 in both modes, without a second splash or a background flash.
