# 12: Settings, light and dark appearance, privacy text

**What to build:** Settings, opened from the HUD, shows progression details, device-local data information, versions, the privacy policy in the app's language, the support address and erasure. The app follows the system light or dark mode with the branded palettes and JetBrains Mono.

**Blocked by:** 05 (Rank identity and badges), 11 (Startup validation, load failures and local-data erasure)

**Status:** ready-for-agent

- [ ] Settings fills compact windows and is a constrained opaque dialog on larger ones. Back and predictive Back follow overlay order, focus returns to the opener, and an open editor survives (IDEA section 9).
- [ ] Progression shows identity, the next named milestone or "Named progression: Final", level, Lifetime XP, current-level XP and rules version; versions show app, schema and rules.
- [ ] The device-local data text from IDEA section 11 and the bundled privacy policy appear in English and German. The policy names Stefan Eideloth-Karger and support@stefan-karger.de. The bundled texts start from the drafts in website pull request https://github.com/stefan-karger/astro-portfolio/pull/8; any wording change is made in both places.
- [ ] Links open the policy page in the app's language and an email to support@stefan-karger.de externally, without task data.
- [ ] The palettes follow IDEA section 10, including the on-fill pair; wallpaper-derived colors are removed; system bar icons match the mode.
- [ ] JetBrains Mono is bundled with its license, with system fallback for other scripts and emoji.
- [ ] Contrast is checked on real rendered states; switching the mode keeps typed input and a live Undo.
