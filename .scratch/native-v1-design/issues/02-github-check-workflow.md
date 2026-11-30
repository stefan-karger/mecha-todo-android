# 02: GitHub check workflow

**What to build:** Every push and every pull request on GitHub runs the debug build, the unit tests and lint, so each later ticket lands on a green build.

**Blocked by:** 01 (Walking skeleton with protected local storage)

**Status:** ready-for-agent

- [ ] The workflow runs on push and on pull_request.
- [ ] It uses the repository's Gradle wrapper and the configured JDK toolchain, with Gradle caching.
- [ ] It runs the debug build, the JVM unit tests and lint, and fails the run on any failure.
- [ ] It needs no secrets, so pull requests from forks also run.
- [ ] One deliberately failing test was pushed on a branch and made the run fail; the evidence is noted in the ticket comments.
