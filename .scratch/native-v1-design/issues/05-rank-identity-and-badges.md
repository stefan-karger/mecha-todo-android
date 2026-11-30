# 05: Rank identity and badges

**What to build:** The HUD and completion feedback show the rank, optional designation and pips derived from Lifetime XP, with the nine approved badges drawn natively. German shows German rank names.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** ready-for-agent

- [ ] Rank, designation, pips and the next named milestone follow IDEA section 3.5. Parity tests cover every base boundary, all 26 designations and the final Zulu.
- [ ] English rank names are Cadet through Marshal. German uses Kadett, Spezialist, Feldwebel, Leutnant, Hauptmann, Major, Oberst, General and Marschall (Q37). Designations Alfa through Zulu are identical in both languages.
- [ ] The nine approved badge geometries are native vectors in the 32-unit grid with transparent negative space, one tint per theme and a small pip renderer; nothing parses SVG at runtime.
- [ ] The HUD shows level, rank and optional designation separately with a visible //. Screen readers hear the identity once, for example "Marshal, designation Alfa" and the approved German equivalent; the duplicate badge is hidden from accessibility.
- [ ] Feedback priority is a new rank, else a new designation, else a level increase.
- [ ] Nothing derived (level, rank, designation, pips, progress) is persisted.
- [ ] Every badge family and a Marshal with a long designation are reviewed in both languages and both themes.
