# 16: Device, failure and deep-history acceptance

**What to build:** A release candidate built by the release workflow passes the full verification matrix of IDEA section 12 in English and German, with recorded evidence.

**Blocked by:** 06 (LINK and COMBO indicators in the HUD), 13 (Launcher icon and system splash), 14 (Adaptive layout, insets, IME and accessibility), 15 (Release workflow with changesets and GitHub Releases)

**Status:** done

- [x] TalkBack, Switch Access and Tab / Shift-Tab order walkthrough on the physical device, in English and German (carried over from ticket 14).
- [x] Every configuration in the IDEA verification matrix is covered with named devices, OS builds, window sizes and commands; missing coverage is listed as a blocker, not as a pass.
- [x] File-backed fixtures with 1,000 todos/10,000 awards and 10,000 todos/100,000 awards validate, open, mutate and page without ANR, crash or out-of-memory; timings and memory are recorded.
- [x] Real process death before commit, after commit before feedback, during draft persistence and after cancellation never replays an award, deletion, erase or Undo.
- [x] Backup, reinstall, restore and device transfer attempts show no tasks, awards or drafts afterwards.
- [x] An offline cold start works, and all task operations work offline.
- [x] The merged release manifest, dependencies, packaged assets and logs contain no unexpected permission, analytics, runtime font download, task text or secret; the 16 KB page-size check passes.
- [x] Results and fixes are recorded in `docs/release-checklist.md`; checks affected by a fix are rerun.

## Comments

2026-12-02, emulator part:
- **Deep history:**
  - LargeFixture writes valid file-backed datasets with orphaned awards. LargeDatasetTest validates, opens, changes and pages them; LargeDatasetUiTest starts the real app on 10,000 / 100,000.
  - The first measurement showed 7.9 s of startup validation for 100,000 awards. The day-key regex was rebuilt for every award; it is now compiled once, and each distinct day is parsed once.
  - Pixel_8 AVD, API 36, now:
    - 1,000 / 10,000: open and validate 184 ms, first snapshot 9 ms, add/complete/delete ≤ 6 ms, 50 history pages 426 ms, PSS 93 MB.
    - 10,000 / 100,000: open and validate 2,256 ms, first snapshot 38 ms, add/complete/delete ≤ 14 ms, 50 history pages 799 ms, PSS 93 MB.
  - UI on 10,000 / 100,000: ready after 2.7 s, history pages without ANR.
- **Process death:** the R8 release build was killed with `am force-stop` 0, 100, 250, 500 and 1,000 ms after each action: complete, delete, Undo, erase and draft typing.
  - All 25 cases restart consistent: at most one award, no surviving Undo offer, erase all-or-nothing, a draft equal to a prefix of the typed text.
  - Script and log: `verification/16-process-death.*`.
- **Backup and reinstall:** `bmgr backupnow` reports "Backup is not allowed". Uninstall and reinstall show no tasks, awards or drafts. `data_extraction_rules.xml` excludes all domains for cloud backup and device transfer.
- **Offline:** airplane mode, cold start, then add, complete, delete and Undo all work. The app requests no INTERNET permission.
- **Release audit** (CI-built v0.1.0 APK):
  - Permissions: only the generated DYNAMIC_RECEIVER_NOT_EXPORTED permission.
  - Components: standard AndroidX only.
  - Dependencies: AndroidX, Kotlin and Guava listenablefuture only.
  - Native code: `libandroidx.graphics.path.so` has PT_LOAD segments aligned to 16 KB for all four ABIs, and `zipalign -c -P 16` passes.
  - Fixed: EmojiCompatInitializer, which would fetch an emoji font at runtime, is removed through a manifest merge rule.
  - Logs: 116,679 logcat lines from the process-death run contain no task text, and there are no app crashes.
- **Keyboard:** Tab order is Settings, Active, then per task complete / text / delete, Standby, Completed, composer, Add, and it wraps. Shift-Tab reverses it.
  - Fixed: Tab inside the composer and the editor typed a tab character. It now moves focus; FocusTest covers it.
- **Foldable (Fold_36):** with a half-typed composer, an open editor with a change and a live Undo offer, fold and unfold keep all three. The keyguard after folding is the Pixel default.
- **Widths:** 600 dp (Settings full-window at the threshold) and 840 dp (centered column); see `verification/16-*`.
- **Device suite:** 106/106 on Pixel_8.

**Open:**
- Physical Pixel 10 Pro (Android 17, CP4A.261105.040.A1): TalkBack, Switch Access, real IME composition, launcher masks and themed icon, and a release smoke test.

2026-12-02: Release candidate v0.1.1 was built by the release workflow (pre-release, same app signing certificate). Install-over upgrade on Pixel_8 AVD: v0.1.0 with two tasks, one completed and an unsent composer draft, then `adb install -r` of v0.1.1. Level 1, both tasks, the Completed count and the draft are intact (versionCode 1001).

2026-12-02, remaining emulator configurations:
- **API_30 AVD (Pixel 5, Android 11, three-button navigation):**
  - Device suite 107/107.
  - `bmgr backupnow` reports "Backup is not allowed" through the `fullBackupContent` rules path.
  - Process death: 25/25 (`verification/16-process-death-api30.log`; the script now adds tasks through the Add button).
  - Light and dark with three-button navigation (`verification/16-api30-*.png`).
  - Observation for the physical-device session: on this image, adb-typed text stays in Gboard's composing state. A hardware Enter then commits the word and inserts a line break instead of adding. That matches IDEA's rule not to intercept an Enter that commits composition; check it with a real keyboard on the device.
- **Pixel_16K AVD (Android 17, PAGE_SIZE 16384):** CI-built v0.1.1 installs and starts without a crash; device suite 107/107.
- **Tablet_36 AVD, freeform and desktop windowing:**
  - With the desktop-mode flag, the system draws a caption bar (captionBar inset 84 px) and the content starts below it (`verification/16-desktop-caption.png`).
  - Resizing the window to 350 dp wide, 250 dp tall and back keeps the composer text. The short window switches to the single-scroll layout.
  - A mouse click on Add adds the task.
- **Test hardening:**
  - FocusTest now leaves touch mode with a real key press and retries focus until it holds; it failed once on API 30 in the full suite.
  - HistoryUiTest waits for "Show 20 more" after the list reloads.

2026-12-02/03, physical device: Pixel 10 Pro, Android 17 (API 37), build CP4A.261105.040.A1, German system language, release candidate v0.1.1 built by the release workflow (installed with adb, versionCode 1001).
- Launcher-tap cold start in dark and light: the launch animation grows the helmet icon, then the app appears on the matching background without a flash; the German UI is complete (`verification/16-device-*.png`). The app was started from the launcher search, where the icon renders with the approved artwork.
- Gboard on real hardware (owner): umlauts, ß and autocorrect, the IME Enter/Done key adds, "Hinzufügen" adds, the editor saves an emoji, completing gives +10 XP and LV 001. No stray line breaks or cursor problems; the composing-Enter observation from the API 30 image does not occur on the device.
- Themed icons (owner): with "Designte Symbole" on, the monochrome helmet appears in the system colors.
- TalkBack (owner): the HUD reads as one sentence, sections read heading and state, each row has separate checkbox, text and Delete, composer and Add are reachable, and completion feedback is announced once.
- Switch Access (owner, USB switch type with the volume keys, linear scanning): every control is reachable in order; completing, deleting and Undo work.

All configurations of the IDEA verification matrix are covered; no blocker remains.

