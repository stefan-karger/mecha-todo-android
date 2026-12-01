# 15: Release workflow with changesets and GitHub Releases

**What to build:** A change on main that carries a changeset opens or updates a "Version Packages" pull request. Merging that pull request builds the signed App Bundle and APK and publishes a GitHub Release with the changelog notes and both files.

**Blocked by:** 02 (GitHub check workflow); owner: app signing keystore created and stored as GitHub Actions secrets (Q38)

**Status:** done

- [x] A private `package.json` holds the version and the changesets CLI as a development dependency; Node files and folders are ignored where needed. The version stays below 1.0.0 during development, and the launch release is 1.0.0.
- [x] Gradle reads the version from `package.json`: versionName is the semantic version and versionCode is major × 1,000,000 + minor × 1,000 + patch (IDEA section 14).
- [x] The changesets action opens or updates the "Version Packages" pull request and writes CHANGELOG.md.
- [x] Merging it builds the release App Bundle and APK signed with the app signing key from secrets, creates tag vX.Y.Z and a GitHub Release with that version's changelog section, and attaches both files.
- [x] The workflow verifies the APK signature; the certificate fingerprint is recorded in `docs/release-checklist.md`.
- [x] No secret appears in the repository or in logs; workflows from forks get no secrets.
- [x] A smoke test of the release build proves the same protected Room opening as the debug build.
- [x] One real run produced a test release, which was then deleted or marked as a pre-release.

## Comments

2026-12-01: Done.
- **Version and changelog:** `package.json` (private, `@changesets/cli` 3.1.0) is the version source. Changesets 3 needs `privatePackages.version: true` for a private package. Gradle derives versionName and versionCode from it.
- **Release workflow:** `.github/workflows/release.yml` runs on pushes to `main` only. The changesets action opens the "Version Packages" PR. The release job runs only for the merged version commit and only if the tag is new. It decodes the key into the runner temp directory, deletes it after the build, refuses a debug-signed APK, and publishes tag, notes and both files. Versions below 1.0.0 become pre-releases.
- **Signing outside CI:** local release builds without the `MECHA_*` variables use the debug key, for smoke tests only.
- **Repo setting:** "Allow GitHub Actions to create and approve pull requests" was enabled. Version PRs created by the workflow token start no check run, so the release job's own build is their check.
- **Real run:** PR #18 → Version Packages PR #19 → pre-release v0.1.0, with `mecha-todo-0.1.0.apk` and `.aab`.
- **Signature:** the downloaded APK is signed by CN=Stefan Eideloth-Karger (SHA-256 `16387d9fcb47ba29a44ea18838d6ccd6899ea3eef5e58ad2a3c49757bc21f764`), and the AAB passes jarsigner.
- **Smoke tests:** the CI APK installs and starts on the Pixel_8 AVD. The locally shrunk release build saves a task and still shows it after force-stop and restart (`verification/15-release-smoke.png`).
- **Alias:** the key alias is now set directly in the workflow, because as a secret it masked every "mecha-todo" in the logs. The `ANDROID_KEY_ALIAS` secret is unused.
