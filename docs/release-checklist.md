# MECHA//TODO release checklist

This file maps the acceptance areas of [IDEA.md](IDEA.md) to evidence. A row is only marked as passed with a named command, device and date. Planned checks are not passes.

## Build decisions

| Decision | Choice and reason | Ticket |
| --- | --- | --- |
| Release shrinking | R8 optimization is enabled for release builds. It keeps the Compose download small; Room and Compose ship their own keep rules. Every release-variant check must therefore run on the shrunk build. | 01 |
| Room integration | Room 2.8.5 with KSP 2.3.14 and the framework SQLite open helper. `openHelperFactory` stays available, which the nondeleting open path requires. No bundled SQLite driver. | 01 |
| Compose BOM | Stays at 2026.02.01. BOM 2026.11.01 pulls Compose test artifacts that require compileSdk 37.1, and the agreed compileSdk is 37. | 01 |
| Coroutines in tests | `kotlinx-coroutines-test` matches the coroutines version the app resolves (1.9.0); a newer test artifact fails at runtime on the device. | 01 |
| Version source | package.json (changesets 3.1.0, private package with privatePackages.version) is the only version. Gradle derives versionName and versionCode = major × 1,000,000 + minor × 1,000 + patch. | 15 |
| Play upload | scripts/play.mjs (no dependencies) instead of a third-party action, so no outside code holds the Play credentials. The service account only has test-track rights. | 17 |
| Release signing | The release workflow decodes the app signing key from GitHub secrets into the runner temp directory and passes it to Gradle through MECHA_* environment variables. Without them a local release build is signed with the debug key for smoke tests; the workflow fails if a release APK carries the debug certificate. | 15 |
| Other libraries | core-ktx 1.19.1, activity-compose 1.13.0, lifecycle 2.11.1, core-splashscreen 1.2.0 (used from ticket 13), androidx.test ext junit 1.3.0, espresso 3.7.0. | 01 |

## Evidence

| Area | Evidence | Result |
| --- | --- | --- |
| Starting point | Template skeleton at 4c96449: `assembleDebug`, `testDebugUnitTest`, `lintDebug` and `connectedDebugAndroidTest` passed on Pixel_8 AVD, Android 16 (API 36), on 2026-12-01 | Passed |
| Protected open path | `connectedDebugAndroidTest` on Pixel_8 AVD, Android 16 (API 36), 2026-12-01: new install, reopen, empty file, foreign file with Retry, foreign SQLite database, damaged database with Retry, missing metadata, metadata stored as text, unsupported clock, no-backup location | Passed (11 device tests) |
| Supported clock bounds | `testDebugUnitTest`, 2026-12-01 | Passed |
| Todo text and capacity parity | `testDebugUnitTest` (TodoTextTest, CapacityTest), 2026-12-01 | Passed |
| Progression parity | `testDebugUnitTest` ProgressionTest and device ProgressionOnDeviceTest against the Web fixture (1,086 thresholds, 2,005 level lookups), 2026-12-01 | Passed |
| Completion and rewards | `testDebugUnitTest` RewardsTest; device CompletionTest (first award, already credited, reopen above capacity, re-complete order, promotion including a Standby completion that raises capacity, LINK, COMBO, clamped update time, four concurrent completions, unsupported clock), 2026-12-01 | Passed |
| Rank identity and badges | `testDebugUnitTest` RanksTest; device RankIdentityTest with the rendered badge sheet `.scratch/native-v1-design/verification/05-badges-light.png`, 2026-12-01 | Passed (light; dark in ticket 12) |
| Daily indicators | `testDebugUnitTest` RewardsTest; device DailyIndicatorsTest (day change, timezone change, LINK plus COMBO) and DailyIndicatorRowTest, 2026-12-01 | Passed |
| Inline editing | device EditTodoTest and InlineEditTest, 2026-12-01 | Passed |
| Delete and Undo | device DeleteTodoTest, UndoTest and InlineEditTest delete flows, 2026-12-01 | Passed |
| History paging | device HistoryPagingTest and HistoryUiTest, 2026-12-01 | Passed |
| Durable drafts | device DraftStorageTest and DraftViewModelTest; real process kill on Pixel_8 AVD with restored composer and edit (verification/10-drafts-*.png), 2026-12-01 | Passed |
| Startup trust and erase | device StartupValidationTest, EraseTest (including a rolled-back test migration) and LocalDataProblemUiTest, 2026-12-01 | Passed |
| Add a task | `connectedDebugAndroidTest` on Pixel_8 AVD, Android 16 (API 36), 2026-12-01: AddTodoTest, ReadyScreenTest (18 device tests in total) | Passed |
| Settings, appearance and privacy text | device SettingsUiTest; light, dark and German screenshots (verification/12-*.png) on Pixel_8 AVD, Android 16 (API 36), 2026-12-01; 101 device tests in total | Passed |
| Rank badges in dark theme | Settings badge in verification/12-settings-dark.png, 2026-12-01 | Passed |
| Launcher icon and system splash | Cold starts (API_26 by `am start`, API_31 and API_37 by launcher tap) and hot starts in light and dark on API_26 (Android 8.0), API_31 (Android 12) and API_37 (Android 17) AVDs; verify-assets.ps1; verification/13-*.png, 2026-12-01; themed icon on the Pixel 10 Pro, 2026-12-03 | Passed |
| Device suite across platforms | `connectedDebugAndroidTest` 101/101 on API_26, Pixel_8 (API 36) and API_37 AVDs, 2026-12-01 | Passed |
| Adaptive layout, insets and focus | Phone portrait and landscape with keyboard, 200% font in German, Tablet_36 and Fold_36 (verification/14-*.png); FocusTest; device suite 103/103 on Pixel_8, Tablet_36 and Fold_36, 2026-12-01; TalkBack and Switch Access on the Pixel 10 Pro, 2026-12-03 | Passed |
| Deep history | LargeDatasetTest and LargeDatasetUiTest on Pixel_8 AVD (API 36), 2026-12-02. 10,000 todos / 100,000 awards: open and validate 2.3 s (was 7.9 s before compiling the day-key check once), first snapshot 38 ms, 50 pages 0.8 s, PSS 93 MB; app ready after 2.7 s, no ANR | Passed |
| Process death | verification/16-process-death.sh on the R8 release build, Pixel_8 AVD: complete, delete, Undo, erase and draft, each killed after 0–1,000 ms (25 cases), 2026-12-02 | Passed |
| Backup, reinstall, transfer | bmgr backupnow: "Backup is not allowed"; reinstall shows no tasks, awards or drafts; extraction rules exclude every domain, 2026-12-02 | Passed |
| Offline | Airplane mode cold start, add, complete, delete and Undo on Pixel_8 AVD, 2026-12-02 | Passed |
| Release manifest and dependency audit | v0.1.0 APK: no runtime permissions, AndroidX-only components and dependencies, no task text in 116,679 logcat lines; EmojiCompat font download removed, 2026-12-02 | Passed |
| 16 KB page size | libandroidx.graphics.path.so PT_LOAD alignment 16 KB on all ABIs; zipalign -P 16 passes; Pixel_16K AVD (Android 17, PAGE_SIZE 16384): v0.1.1 installs and runs, device suite 107/107, 2026-12-02 | Passed |
| Keyboard focus order | Tab and Shift-Tab walk on Pixel_8 AVD; Tab in text fields moves focus (FocusTest), 2026-12-02 | Passed |
| Foldable continuity | Fold_36 AVD fold and unfold with composer text, open editor and live Undo, 2026-12-02 | Passed |
| Upgrade install | CI-built v0.1.0 to v0.1.1 with adb install -r on Pixel_8 AVD: tasks, award, level and composer draft kept, 2026-12-02 | Passed |
| API 30 phone | API_30 AVD (Android 11, three-button navigation): device suite 107/107, fullBackupContent refuses backup, process death 25/25, light and dark, 2026-12-02 | Passed |
| Desktop windowing and resizing | Tablet_36 AVD with desktop mode: caption bar inset respected, resize to 350 dp × 250 dp and back keeps input, mouse click adds, 2026-12-02 | Passed |
| Physical device | Pixel 10 Pro, Android 17 (CP4A.261105.040.A1), v0.1.1 from the release workflow, 2026-12-02/03: launcher start in dark and light without flash, German UI; owner checks of Gboard input (umlauts, autocorrect, Enter, emoji), themed icon, TalkBack and Switch Access | Passed |
| Release manifest audit 0.1.3 | `aapt2 dump` of the released v0.1.3 APK: only the AndroidX-internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, no INTERNET or AD_ID, 69 bundled libraries all `androidx.*` or `kotlinx.coroutines`, backup disabled; basis of `docs/store/declarations.md`, 2026-12-04 | Passed |
| Launch candidate 1.0.0 | Release workflow at 6e2435b, versionCode 1000000, uploaded to the internal track; no change under app/ or gradle/ since v0.1.3; APK file list and manifest (apart from the version) identical to v0.1.3; signed with the app signing certificate (apksigner), 2026-12-04. Hashes in docs/store/handoff-1.0.0.md | Passed |
| Internal test | Owner installed the app from the Play internal track on the Pixel 10 Pro and ran the core flow; no feedback required a fix, 2026-12-04 | Passed |
| Play internal track | v0.1.2 uploaded through the Play Developer API (versionCode 1002) and updated from the Play Store on the Pixel 10 Pro; production commit refused with HTTP 403; reused versionCode refused with a clear workflow error and the GitHub Release intact, 2026-12-03 | Passed |
| Release build | `assembleRelease` and `bundleRelease` with R8, 2026-12-01; local smoke test of the shrunk APK on Pixel_8: fresh start, add a task, force-stop, restart shows the task (verification/15-release-smoke.png) | Passed |
| App signing certificate | CN=Stefan Eideloth-Karger, C=DE; SHA-256 `16387d9fcb47ba29a44ea18838d6ccd6899ea3eef5e58ad2a3c49757bc21f764`; APK Signature Scheme v2 (minSdk 26), checked with apksigner on the released mecha-todo-0.1.0.apk; the AAB passes jarsigner -verify, 2026-12-01 | Recorded |
| Release workflow | Changeset merged in PR #18 opened "Version Packages" PR #19 (0.0.1 → 0.1.0, CHANGELOG.md). Merging it built and signed the AAB and APK in CI and published pre-release v0.1.0 with both files and the changelog notes. The CI-built APK installs and starts on the Pixel_8 AVD (versionCode 1000), 2026-12-01 | Passed |
| GitHub check workflow | Debug build, unit tests and lint on push and pull_request; a deliberately failing test failed the run (ticket 02), 2026-12-01 | Passed |

Detailed run notes belong in `.scratch/native-v1-design/verification/` and must not contain task content, credentials or identity documents.
