## Agent skills

### Issue tracker

Issues, specs, and implementation tickets are local Markdown files under `.scratch/`. Never publish or modify them in an external issue tracker. See `docs/agents/issue-tracker.md`.

### Domain docs

This repository uses the single-context domain documentation layout. See `docs/agents/domain.md`.

## KISS / Architecture

see `docs/KISS_GUIDELINES.md`

## Approved Android specification

Read these before changing product code:

- `docs/IDEA.md`: the approved native Android specification. Section 13 lists every deliberate difference from Web V1.
- `docs/IMPLEMENTATION_PLAN.md`: delivery phases, acceptance gates, and the approved ticket breakdown (tickets in `.scratch/native-v1-design/issues/`).
- `docs/DECISION_LOG.md`: the interview decisions behind the specification and later changes to them.
- `docs/PLAY_RELEASE_CHECKLIST.md`: the owner's Google Play release checklist.

Precedence for Android work:

1. Explicit native decisions in `docs/IDEA.md`.
2. Web V1 `CONTEXT.md` for everything IDEA does not change.
3. Web V1 code and tests for exact algorithms, constants, and copy.

If a source lower in this list contradicts a higher one, follow the higher one. If IDEA is silent or ambiguous on a product question, ask instead of copying web behavior.

## Canonical Web V1 Reference

The completed MECHA//TODO Web V1 is available locally at:

`_reference/mecha-todo/`

Treat this checkout as read-only. Never modify files inside `_reference/`.

### Source of truth

For inherited product and domain behavior, use:

`_reference/mecha-todo/CONTEXT.md`

Android overrides in `docs/IDEA.md` take precedence over it. For example, Android
stores data on the device and works offline, so use "device-local" where the Web
context says "browser-local".

For exact algorithms and constants, inspect:

- `_reference/mecha-todo/src/domain/`
- `_reference/mecha-todo/src/config/`
- the corresponding automated tests

For visual and interaction behavior, inspect the running Web V1,
its source, tests, and approved assets.

The Web V1 is a behavioral and visual reference, not an architecture
template. Do not mechanically translate SolidJS, IndexedDB, browser
state, CSS, or other web-specific implementation details into Android.

Implement the same product behavior using idiomatic native Android,
Kotlin, Jetpack Compose, Room, and Android platform conventions.

Android-specific implementation decisions documented in this repository
may differ from the Web implementation, but changes to product/domain
semantics must be explicit.
