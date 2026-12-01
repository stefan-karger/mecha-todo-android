# 18: Store assets in English and German and submission handoff

**What to build:** The Play listing is complete in English and German, with screenshots, feature graphics, texts, release notes and declaration drafts based on the audited release. The internal test is done and the owner gets a handoff that ends right before publication.

**Blocked by:** 16 (Device, failure and deep-history acceptance), 17 (Automatic upload to the Play internal track); owner: both privacy pages online and support@stefan-karger.de tested

**Status:** ready-for-agent

- [ ] Six phone screenshots per language follow the store brief, captured from the app running in that language with valid seeded data per scenario; the capture conditions are recorded in the manifest.
- [ ] A 1024 by 500 feature graphic exists for each language; the 512 by 512 icon is the approved one.
- [ ] The owner approved every German string in `values-de/strings.xml`.
- [ ] Title, short and full description, screenshot alt texts and 1.0.0 release notes exist in English and German, are approved by the owner and stay within Play's limits.
- [ ] Drafts for Data safety, content rating, target audience, ads, app access, Health and Financial features come from the audited release.
- [ ] The English and German privacy policy texts match the app's bundled texts word for word.
- [ ] Website pull request https://github.com/stefan-karger/astro-portfolio/pull/8 is finalized: privacy texts checked against the release (permissions, backup exclusion, error reports, German UI labels), date updated, and the "in development" note on both app pages replaced by the Google Play link. Then squash-merge it; auto-merge with squash is allowed once the final texts are in. Until then the pull request stays open. If Play Console demands a live privacy policy URL earlier, for example for the first internal-track upload, merge the current draft first and finalize it in a follow-up pull request.
- [ ] Internal test feedback and resulting fixes are recorded.
- [ ] The handoff lists artifact hashes, version and revision, test results, declarations, assets and the remaining Console steps; nothing is published.
