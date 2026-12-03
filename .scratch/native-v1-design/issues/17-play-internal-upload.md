# 17: Automatic upload to the Play internal track

**What to build:** After the GitHub Release, the release workflow uploads the App Bundle to the Play internal testing track, so testers get each release without a manual upload.

**Blocked by:** 15 (Release workflow with changesets and GitHub Releases); owner: organization Play account verified, app created with the own app signing key, first App Bundle uploaded manually, service account with test-track rights only stored as a GitHub secret

**Status:** done

- [x] The release workflow uploads the signed App Bundle to the internal track through the Google Play Developer API as its last step.
- [x] Release notes for the internal track come from the changelog of that version.
- [x] The service account cannot release to production; a test confirms that a production attempt is refused.
- [x] A rejected upload, for example a reused versionCode, fails the workflow with a clear message and leaves the GitHub Release intact.
- [x] One real release appeared on the internal track and installed on a device through the Play Store.

## Comments

2026-12-03: Done.
- **Upload:** `scripts/play.mjs` talks to the Google Play Developer API without dependencies. It signs the service-account JWT with Node's crypto and works through edits: upload bundle → assign track → commit. A failed edit is discarded. I chose this over a third-party action, so no outside code holds the Play credentials. Transient 429/5xx answers are retried three times.
- **Release workflow:** the upload is the last step of the release job, with that version's changelog section as release notes (commit prefixes removed, at most 500 characters).
- **Production lock:** `play-permissions.yml` (manual) tries to commit a production draft. Google checks the production permission only at commit time; assigning a draft to the track inside an uncommitted edit is allowed even without it, which the first version of the check showed. Run 47196382572 was refused with HTTP 403 "The caller does not have permission". The service account has only "Apps in Test-Tracks veröffentlichen" and "Test-Tracks verwalten und Testerlisten bearbeiten".
- **Rejected uploads:**
  - In the first real release, v0.1.2, Google answered the track assignment with HTTP 503. The workflow failed with its message and the GitHub Release stayed intact.
  - `play-upload.yml` (manual) then uploaded the existing release: versionCode 1002 is on the internal track (run 47199544651).
  - A second upload of the same version failed with "Version code 1002 has already been used" (run 47199693082); the GitHub Release was unchanged.
- **Device:** the Pixel 10 Pro received 0.1.2 from the Play Store; Settings → Versions shows 0.1.2.
- **Release names:** uploads now use the Console's naming, for example "1002 (0.1.2)".

