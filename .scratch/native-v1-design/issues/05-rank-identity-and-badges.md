# 05: Rank identity and badges

**What to build:** The HUD and completion feedback show the rank, optional designation and pips derived from Lifetime XP, with the nine approved badges drawn natively. German shows German rank names.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** done

- [x] Rank, designation, pips and the next named milestone follow IDEA section 3.5. Parity tests cover every base boundary, all 26 designations and the final Zulu.
- [x] English rank names are Cadet through Marshal. German uses Kadett, Spezialist, Feldwebel, Leutnant, Hauptmann, Major, Oberst, General and Marschall (Q37). Designations Alfa through Zulu are identical in both languages.
- [x] The nine approved badge geometries are native vectors in the 32-unit grid with transparent negative space, one tint per theme and a small pip renderer; nothing parses SVG at runtime.
- [x] The HUD shows level, rank and optional designation separately with a visible //. Screen readers hear the identity once, for example "Marshal, designation Alfa" and the approved German equivalent; the duplicate badge is hidden from accessibility.
- [x] Feedback priority is a new rank, else a new designation, else a level increase.
- [x] Nothing derived (level, rank, designation, pips, progress) is persisted.
- [ ] Every badge family and a Marshal with a long designation are reviewed in both languages and both themes. (Badges reviewed in the default light theme; dark theme and German review move to ticket 12 with the real palettes.)

## Comments

2026-12-01: Done except the last review item. Ranks, designations, pips and the next named milestone follow Web V1 with JVM parity tests. The nine badges are native ImageVectors built from the approved polygon points (Colonel uses even-odd fill for its frame); `.scratch/native-v1-design/verification/05-badges-light.png` shows all of them with pips at 32 dp and 96 dp. The HUD shows badge, LV, rank and an optional "// designation"; screen readers get one description such as "Level 50, Marshal, designation Alfa: 0 of N XP". German rank names follow Q37. The dark-theme and German visual review is carried into ticket 12, where the branded palettes arrive.
