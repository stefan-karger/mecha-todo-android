# 16: Device, failure and deep-history acceptance

**What to build:** A release candidate built by the release workflow passes the full verification matrix of IDEA section 12 in English and German, with recorded evidence.

**Blocked by:** 06 (LINK and COMBO indicators in the HUD), 13 (Launcher icon and system splash), 14 (Adaptive layout, insets, IME and accessibility), 15 (Release workflow with changesets and GitHub Releases)

**Status:** ready-for-agent

- [ ] TalkBack, Switch Access and Tab / Shift-Tab order walkthrough on the physical device, in English and German (carried over from ticket 14).
- [ ] Every configuration in the IDEA verification matrix is covered with named devices, OS builds, window sizes and commands; missing coverage is listed as a blocker, not as a pass.
- [ ] File-backed fixtures with 1,000 todos/10,000 awards and 10,000 todos/100,000 awards validate, open, mutate and page without ANR, crash or out-of-memory; timings and memory are recorded.
- [ ] Real process death before commit, after commit before feedback, during draft persistence and after cancellation never replays an award, deletion, erase or Undo.
- [ ] Backup, reinstall, restore and device transfer attempts show no tasks, awards or drafts afterwards.
- [ ] An offline cold start works, and all task operations work offline.
- [ ] The merged release manifest, dependencies, packaged assets and logs contain no unexpected permission, analytics, runtime font download, task text or secret; the 16 KB page-size check passes.
- [ ] Results and fixes are recorded in `docs/release-checklist.md`; checks affected by a fix are rerun.
