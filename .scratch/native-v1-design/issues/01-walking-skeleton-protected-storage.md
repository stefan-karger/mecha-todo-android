# 01: Walking skeleton with protected local storage

**What to build:** The app starts, shows Opening, and then shows an empty task screen backed by a real file-backed Room database. If the stored file cannot be opened or trusted, the app shows the LocalDataProblem screen with Retry and never deletes, repairs or recreates the file. English and German string resources exist from the first commit.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Compatible stable Room (2.8.x line), KSP, lifecycle and core-splashscreen versions are pinned in the version catalog without changing the agreed AGP/Kotlin stack, and the pinned Room version exposes `openHelperFactory` (plan phase 01).
- [ ] The release-shrinking (R8) decision and its reason are recorded in `docs/release-checklist.md`, which this ticket creates.
- [ ] The database `mecha-todo.db` lives in the app-private no-backup directory and opens through one narrow open-helper adapter that never deletes on corruption and disables data-loss recovery (IDEA section 7).
- [ ] A new install creates schema version 1 with one app_meta row (id 0, both counters 0, rules version 1, validated createdAt); the schema is exported to version control.
- [ ] An existing empty, foreign or damaged file leads to LocalDataProblem with "Local data could not be opened." and Retry; the file is preserved, and Retry inspects the same file.
- [ ] App backup and device transfer are disabled through the manifest, the old full-backup rules and both data-extraction sections (IDEA section 11).
- [ ] English is the default string resource and German exists alongside it; the generated locale config uses `unqualifiedResLocale=en-US`; lint `MissingTranslation` fails the build.
- [ ] The application container and the manual ViewModel factory exist only as far as this slice needs them.
- [ ] File-backed instrumented tests prove preservation for corrupt, empty and foreign files; debug build, unit tests and lint pass.
