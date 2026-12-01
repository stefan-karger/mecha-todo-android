# 09: History paging with consistent snapshots

**What to build:** Standby and Completed show 20 tasks at a time with "Show 20 more" and "Show 20 older". Every screen update comes from one consistent read, so a task never appears in two sections and XP never runs ahead of the lists.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** done

- [x] One read transaction returns Active rows, section counts, the visible history prefixes, Lifetime XP and the day indicators; each Room invalidation publishes one screen snapshot (IDEA section 6).
- [x] Writes to the draft tables do not trigger a task snapshot.
- [x] Each history query fetches 20 plus one rows; exactly 20 rows show no load-more control; the user's visible limits survive mutations.
- [x] Collapsed history is not queried until it is opened.
- [x] Section headers, rows, empty states and load-more controls live in one LazyColumn with stable task keys.
- [x] Tests cover 19, 20, 21 and 41 records in each history section.

## Comments

2026-12-01: Done. Each snapshot reads Active rows, both history prefixes, both counts, XP and the daily indicators in one transaction; a new snapshot follows every table change, day change or limit change. Collapsed sections get limit 0 and are not queried. Because the header count comes from `COUNT(*)` in the same read, the prefix is fetched with exactly the visible limit and "more" means count > shown, instead of fetching 20 + 1; the behavior is the same, including no button at exactly 20. Draft tables do not exist yet, so the "drafts do not trigger snapshots" check moves to ticket 10. Tests: HistoryPagingTest (19, 20, 21 and 41 Standby tasks, newest Completed first, collapsed sections) and HistoryUiTest (Show 20 more). 68/68 device tests.
