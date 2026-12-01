# 13: Launcher icon and system splash

**What to build:** The launcher shows the approved MECHA//TODO adaptive icon and label. A cold start shows the system splash with the helmet on the light or dark background that matches the app.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** in-progress (waiting for API 26, 31 and 37 emulator images)

- [ ] The approved launcher resources from `docs/assets/appicon/` replace every template icon reference, including roundIcon; Android 13 and later get the monochrome layer; the asset verification script passes.
- [ ] The launcher label is MECHA//TODO.
- [ ] The system splash is installed before `super.onCreate` with the prepared starting theme, on #F5F1F8 in light mode and #09070D in dark mode; the normal window and first Compose frame match.
- [ ] No keep-on-screen condition waits on disk or a timer; slow startup shows the Opening screen instead.
- [ ] Cold and warm starts are checked on API 26, 31 and 37 in both modes, without a second splash or a background flash.

## Comments

2026-12-01: Implemented on branch `ticket/13-launcher-icon-and-splash`, not merged yet. The template icons are replaced by the approved family from `docs/assets/appicon/android` (API 26 definition in `mipmap-anydpi`, monochrome in `mipmap-anydpi-v33`), and `roundIcon` points to the same icon. `verify-assets.ps1` passes. The label is MECHA//TODO. `Theme.MechaTodo.Starting` uses `@color/app_background` (#F5F1F8 light, #09070D night) with `ic_splash`, and `installSplashScreen()` runs before `super.onCreate` without a keep-on-screen condition. Lint keeps two expected warnings: the 288 dp splash vector (VectorRaster), which the splash spec requires, and the missing monochrome layer in the API 26 file, which is deliberate. Checked on Pixel_8 API 36: light and dark cold start, and the first frame after the splash (`verification/13-*-api36.png`); 101/101 device tests. Observation: the Pixel launcher cuts the label to "MECHA//TO…" in its app grid. Open: cold and warm starts on API 26, 31 and 37 in both modes, plus launcher masks and themed icons.
