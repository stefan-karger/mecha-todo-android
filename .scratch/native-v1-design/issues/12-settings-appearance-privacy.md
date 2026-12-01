# 12: Settings, light and dark appearance, privacy text

**What to build:** Settings, opened from the HUD, shows progression details, device-local data information, versions, the privacy policy in the app's language, the support address and erasure. The app follows the system light or dark mode with the branded palettes and JetBrains Mono.

**Blocked by:** 05 (Rank identity and badges), 11 (Startup validation, load failures and local-data erasure)

**Status:** done

- [x] Settings fills compact windows and is a constrained opaque dialog on larger ones. Back and predictive Back follow overlay order, focus returns to the opener, and an open editor survives (IDEA section 9).
- [x] Progression shows identity, the next named milestone or "Named progression: Final", level, Lifetime XP, current-level XP and rules version; versions show app, schema and rules.
- [x] The device-local data text from IDEA section 11 and the bundled privacy policy appear in English and German. The policy names Stefan Eideloth-Karger and support@stefan-karger.de. The bundled texts start from the drafts in website pull request https://github.com/stefan-karger/astro-portfolio/pull/8; any wording change is made in both places.
- [x] Links open the policy page in the app's language and an email to support@stefan-karger.de externally, without task data.
- [x] The palettes follow IDEA section 10, including the on-fill pair; wallpaper-derived colors are removed; system bar icons match the mode.
- [x] JetBrains Mono is bundled with its license, with system fallback for other scripts and emoji.
- [x] Contrast is checked on real rendered states; switching the mode keeps typed input and a live Undo.

## Comments

2026-12-01: Done. A sliders button in the HUD opens Settings, a full-window dialog below 600 dp width and a constrained opaque dialog (max 560 dp) above. Its open state is saveable, so it stays above a restored editor. Close and Back dismiss only Settings; an open editor and its typed text stay. Focus return relies on the Compose dialog and is checked again with TalkBack in ticket 14. Sections: Progression (badge, identity, next named milestone or "Final", level, Lifetime XP, current-level XP, rules version), device-local data, the bundled privacy policy in the app's language, support, versions and "Erase local data" with the confirmation from ticket 11. The policy text is generated from the website drafts in astro-portfolio PR #8 by `scripts/privacy-policy-to-text.mjs`; rerun it after any wording change there. "Open privacy policy online" and "Email support" use ACTION_VIEW and ACTION_SENDTO without task data. Branded light and dark palettes replace the template and wallpaper colors; the Settings dialog window sets its own bar icon appearance. JetBrains Mono Regular and Bold are bundled with the OFL in `assets/licenses`; other scripts and emoji fall back to the system font. Evidence: SettingsUiTest (content, Close and Back keep the editor, erase from Settings, recreation keeps typed input, live Undo and open Settings), 101/101 device tests on Pixel_8 API 36; screenshots `verification/12-main-light.png`, `12-main-dark.png`, `12-settings-light.png`, `12-settings-dark.png`, `12-settings-end-dark-de.png`. The first light screenshot showed white status bar icons over Settings; fixed and rechecked.

2026-12-01, follow-up: the owner asked for collapsible sections after reviewing the screenshots (Q40). every section after Progression starts closed with a rotating chevron as one accordion with thin rules (`verification/12-settings-collapsed-light.png`, `12-settings-support-open-light.png`). Also fixed: on a Windows checkout git stored `privacy_policy.txt` with CRLF, so the bundled policy rendered empty; Settings now normalizes line endings, and SettingsUiTest checks the policy text through the returned node rather than the scroll container. UndoTest and DraftViewModelTest now cancel their ViewModels before closing the repository, which fixed a crash that could abort a later test.
