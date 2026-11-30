# 09: History paging with consistent snapshots

**What to build:** Standby and Completed show 20 tasks at a time with "Show 20 more" and "Show 20 older". Every screen update comes from one consistent read, so a task never appears in two sections and XP never runs ahead of the lists.

**Blocked by:** 04 (Complete and reopen tasks with exact-once XP)

**Status:** ready-for-agent

- [ ] One read transaction returns Active rows, section counts, the visible history prefixes, Lifetime XP and the day indicators; each Room invalidation publishes one screen snapshot (IDEA section 6).
- [ ] Writes to the draft tables do not trigger a task snapshot.
- [ ] Each history query fetches 20 plus one rows; exactly 20 rows show no load-more control; the user's visible limits survive mutations.
- [ ] Collapsed history is not queried until it is opened.
- [ ] Section headers, rows, empty states and load-more controls live in one LazyColumn with stable task keys.
- [ ] Tests cover 19, 20, 21 and 41 records in each history section.
