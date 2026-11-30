# 06: LINK and COMBO indicators in the HUD

**What to build:** The HUD shows LINK READY or LINK ACTIVE and the one-away COMBO hint side by side, based on today's stored awards. The indicators stay current when the app returns to the foreground, after every change, when the clock or timezone changes, and at local midnight.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** ready-for-agent

- [ ] LINK READY shows when yesterday has an award and today has none; LINK ACTIVE shows when an award today has LINK.
- [ ] COMBO 4/5, 9/10, 14/15 or 19/20 shows only when today's highest stored daily ordinal is one short of the milestone, including valid ordinal gaps; it is hidden otherwise (IDEA section 4, Q16).
- [ ] Both indicators can show together; they wrap instead of overlapping or truncating, and both labels are exposed to accessibility.
- [ ] The display refreshes on foreground entry, after mutations, on date, time and timezone changes, and once at the next local midnight while visible. There is no alarm, service or WorkManager job.
- [ ] Tests cover daylight-saving changes, a timezone change while visible and a gap in today's ordinals; reward amounts are unchanged.
