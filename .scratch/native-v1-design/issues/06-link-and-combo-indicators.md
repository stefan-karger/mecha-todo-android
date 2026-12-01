# 06: LINK and COMBO indicators in the HUD

**What to build:** The HUD shows LINK READY or LINK ACTIVE and the one-away COMBO hint side by side, based on today's stored awards. The indicators stay current when the app returns to the foreground, after every change, when the clock or timezone changes, and at local midnight.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** done

- [x] LINK READY shows when yesterday has an award and today has none; LINK ACTIVE shows when an award today has LINK.
- [x] COMBO 4/5, 9/10, 14/15 or 19/20 shows only when today's highest stored daily ordinal is one short of the milestone, including valid ordinal gaps; it is hidden otherwise (IDEA section 4, Q16).
- [x] Both indicators can show together; they wrap instead of overlapping or truncating, and both labels are exposed to accessibility.
- [x] The display refreshes on foreground entry, after mutations, on date, time and timezone changes, and once at the next local midnight while visible. There is no alarm, service or WorkManager job.
- [x] Tests cover daylight-saving changes, a timezone change while visible and a gap in today's ordinals; reward amounts are unchanged.

## Comments

2026-12-01: Done. Indicators come from stored awards and the current calendar inside the snapshot read; the ViewModel can request a new snapshot without a database change. The screen refreshes on every start, on time/date/timezone broadcasts and at the next local midnight while shown, with no alarm or background work. Tests: JVM rules including gaps, device tests for day change, timezone change and LINK plus COMBO together, and a narrow-window layout test. The broadcast and midnight triggers themselves are checked by hand, not by an automated test; ticket 16 repeats them on devices.
