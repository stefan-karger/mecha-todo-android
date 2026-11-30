# 15: Release workflow with changesets and GitHub Releases

**What to build:** A change on main that carries a changeset opens or updates a "Version Packages" pull request. Merging that pull request builds the signed App Bundle and APK and publishes a GitHub Release with the changelog notes and both files.

**Blocked by:** 02 (GitHub check workflow); owner: app signing keystore created and stored as GitHub Actions secrets (Q38)

**Status:** ready-for-agent

- [ ] A private `package.json` holds the version and the changesets CLI as a development dependency; Node files and folders are ignored where needed. The version stays below 1.0.0 during development, and the launch release is 1.0.0.
- [ ] Gradle reads the version from `package.json`: versionName is the semantic version and versionCode is major × 1,000,000 + minor × 1,000 + patch (IDEA section 14).
- [ ] The changesets action opens or updates the "Version Packages" pull request and writes CHANGELOG.md.
- [ ] Merging it builds the release App Bundle and APK signed with the app signing key from secrets, creates tag vX.Y.Z and a GitHub Release with that version's changelog section, and attaches both files.
- [ ] The workflow verifies the APK signature; the certificate fingerprint is recorded in `docs/release-checklist.md`.
- [ ] No secret appears in the repository or in logs; workflows from forks get no secrets.
- [ ] A smoke test of the release build proves the same protected Room opening as the debug build.
- [ ] One real run produced a test release, which was then deleted or marked as a pre-release.
