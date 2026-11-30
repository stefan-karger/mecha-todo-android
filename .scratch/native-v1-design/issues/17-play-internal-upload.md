# 17: Automatic upload to the Play internal track

**What to build:** After the GitHub Release, the release workflow uploads the App Bundle to the Play internal testing track, so testers get each release without a manual upload.

**Blocked by:** 15 (Release workflow with changesets and GitHub Releases); owner: organization Play account verified, app created with the own app signing key, first App Bundle uploaded manually, service account with test-track rights only stored as a GitHub secret

**Status:** ready-for-agent

- [ ] The release workflow uploads the signed App Bundle to the internal track through the Google Play Developer API as its last step.
- [ ] Release notes for the internal track come from the changelog of that version.
- [ ] The service account cannot release to production; a test confirms that a production attempt is refused.
- [ ] A rejected upload, for example a reused versionCode, fails the workflow with a clear message and leaves the GitHub Release intact.
- [ ] One real release appeared on the internal track and installed on a device through the Play Store.
