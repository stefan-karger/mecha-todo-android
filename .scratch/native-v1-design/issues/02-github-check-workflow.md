# 02: GitHub check workflow

**What to build:** Every push and every pull request on GitHub runs the debug build, the unit tests and lint, so each later ticket lands on a green build.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** done

- [x] The workflow runs on push and on pull_request.
- [x] It uses the repository's Gradle wrapper and the configured JDK toolchain, with Gradle caching.
- [x] It runs the debug build, the JVM unit tests and lint, and fails the run on any failure.
- [x] It needs no secrets, so pull requests from forks also run.
- [x] One deliberately failing test was pushed on a branch and made the run fail; the evidence is noted in the ticket comments.

## Comments

2026-12-01: Done. Workflow `.github/workflows/check.yml` runs on push and pull_request with Java 25 (the Gradle daemon toolchain) and uploads reports on failure. First run passed: https://github.com/stefan-karger/mecha-todo-android/actions/runs/46612364409. A probe branch with a deliberately failing unit test failed as expected: https://github.com/stefan-karger/mecha-todo-android/actions/runs/46612964727 (`CiFailureProbeTest > failsOnPurpose FAILED`); the branch was deleted. The Gradle wrapper is now executable in git.
