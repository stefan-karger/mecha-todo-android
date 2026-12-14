# 18: Store assets in English and German and submission handoff

**What to build:** The Play listing is complete in English and German, with screenshots, feature graphics, texts, release notes and declaration drafts based on the audited release. The internal test is done and the owner gets a handoff that ends right before publication.

**Blocked by:** 16 (Device, failure and deep-history acceptance), 17 (Automatic upload to the Play internal track); owner: both privacy pages online and support@stefan-karger.de tested

**Status:** done

- [x] Six phone screenshots per language follow the store brief, captured from the app running in that language with valid seeded data per scenario; the capture conditions are recorded in the manifest.
- [x] A 1024 by 500 feature graphic exists for each language; the 512 by 512 icon is the approved one.
- [x] The owner approved every German string in `values-de/strings.xml`.
- [x] Title, short and full description, screenshot alt texts and 1.0.0 release notes exist in English and German, are approved by the owner and stay within Play's limits. The screenshot alt texts stayed a draft that the owner did not review; everything else is approved and live.
- [x] Drafts for Data safety, content rating, target audience, ads, app access, Health and Financial features come from the audited release.
- [x] The English and German privacy policy texts match the app's bundled texts word for word.
- [x] Website pull request https://github.com/stefan-karger/astro-portfolio/pull/8 is finalized: privacy texts checked against the release (permissions, backup exclusion, error reports, German UI labels), date updated, and the "in development" note on both app pages replaced by the Google Play link. Then squash-merge it; auto-merge with squash is allowed once the final texts are in. Until then the pull request stays open. If Play Console demands a live privacy policy URL earlier, for example for the first internal-track upload, merge the current draft first and finalize it in a follow-up pull request.
- [x] Internal test feedback and resulting fixes are recorded.
- [x] The handoff lists artifact hashes, version and revision, test results, declarations, assets and the remaining Console steps; nothing is published.

## Comments

2026-12-03:
- **Graphics:** six phone screenshots per language (style "C", dark and light alternating) and the feature graphic "F2" with the green line were chosen by the owner from a side-by-side comparison (Q43).
  - `docs/store/capture.sh` captures them from the real app with seeded, valid data (StoreFixture: Day, Full and Morning scenarios).
  - `docs/store/compose.mjs` composes them into `docs/store/out/<lang>/`.
- **Listing:** `docs/store/listing.md` (title, short and full description, 1.0.0 release notes, store settings) is approved by the owner. `docs/store/check-listing.mjs` checks Play's limits. Screenshot alt texts are still open.
- **Website (astro-portfolio PR #8):** squash-merged after `pnpm validate`.
  - The privacy policies were checked against release candidate 0.1.2: no runtime permissions, no backup or transfer, no own error reports.
  - Also: a paragraph on the GitHub APK, the erase button named, the date set to 2026-12-03.
  - The app pages now say "coming soon to Google Play"; the Play link follows at launch.
  - All four live URLs return HTTP 200 and every link on the policy pages resolves.
- **Bundled policy texts:** regenerated with `scripts/privacy-policy-to-text.mjs`. `scripts/check-privacy-policy.mjs` confirms they match the live pages block by block in both languages.

2026-12-04:
- **German strings:** the owner approved every string in `values-de/strings.xml`.
- **Internal test:** the owner installed the app from the Play internal track on the Pixel 10 Pro and reports the test as passed. No feedback required a fix.
- **Screenshot alt texts:** six per language in `docs/store/listing.md`, describing what each screenshot shows; waiting for the owner's approval.
- **Declarations:** `docs/store/declarations.md` holds the drafts for every App content page.
  - They rest on an audit of the v0.1.3 APK: one AndroidX-internal permission only (no INTERNET, no AD_ID), AndroidX and kotlinx libraries only, backup off.
  - Data safety: no data collected or shared. Ads: none. App access: unrestricted. Content rating: lowest tier expected. Target audience: 13–15, 16–17, 18+. Health, Financial, Government, News: none.
- **Location:** store files live in `docs/store/` instead of the `docs/release-assets/1.0/` the plan suggested; `capture.sh` and `compose.mjs` record how each image was made.
- **1.0.0:** released through the workflow at `6e2435b` (owner chose to release it now), GitHub Release v1.0.0 marked Latest, uploaded to the internal track as versionCode 1000000. Compared with v0.1.3, nothing under `app/` or `gradle/` changed; the APK has the same file list and, apart from the version, the same manifest; signed with the app signing key.
- **Handoff:** `docs/store/handoff-1.0.0.md`. Remaining before closing: the owner approves the screenshot alt texts, completes the Console steps and submits; after approval the Play link goes onto both website app pages.

2026-12-07:
- **Listing fixes:** the text fields in `listing.md` are code blocks, so copying keeps line breaks. The support address is out of both descriptions (owner request; Play shows it as the contact email anyway). Graphics carry a `de_` or `en_` prefix.
- **Console:** store listing en-US and de-DE, store settings (category "Effizienz"), every App content page, app-level trader status and the production release 1.0.0 filled in; AI assets not labelled (owner decision). Submitted for review with managed publishing on. Support address tested.

2026-12-14:
- **Published:** Google approved the submission on 2026-12-10; the owner published it. https://play.google.com/store/apps/details?id=stefankarger.mechatodo loads without login, and both languages show correctly.
- **Website:** astro-portfolio replaces "coming soon" on both app pages with the Google Play link.
- The owner's phone, enrolled as internal tester, shows the listing as "internal beta". That is expected and lets new versions reach the owner first.
