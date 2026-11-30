# Domain docs

How agent skills should consume this repository's domain documentation when exploring the codebase.

## Before exploring

This repository has no root `CONTEXT.md` and no `docs/adr/` directory. The domain sources are:

| Source | Use it for |
| --- | --- |
| `_reference/mecha-todo/CONTEXT.md` | The inherited Web V1 glossary and product rules |
| `docs/IDEA.md` | The approved Android specification and every deliberate difference from Web V1 (section 13) |
| `docs/DECISION_LOG.md` | Why each native decision was made |

When IDEA and the Web context disagree, IDEA wins for Android. Do not propose creating extra domain documentation before the work exposes a term or decision worth recording.

## Use the glossary's vocabulary

When output names a domain concept in a ticket, proposal, hypothesis, or test, use the established term: todo, Active, Standby, Completed, completion award, Lifetime XP, LINK, COMBO, rules version, local data problem. Do not replace these terms with synonyms.

Android changes some Web wording:

- Say "device-local" or "stored on this device", never "browser-local". Android core use works offline, unlike Web V1.
- Say "Active", not "Active Bay".
- A local data problem means the app could not open or trust its Room/SQLite data, not IndexedDB.
- "Draft" means the optional composer draft or the optional inline-edit draft. Neither is authoritative data.

If a needed concept is absent, reconsider whether it belongs to the domain. If it does, note the gap for later domain modeling.

## Flag decision conflicts

If proposed work conflicts with a settled decision in `docs/IDEA.md` section 13 or `docs/DECISION_LOG.md`, state the conflict instead of silently overriding the decision.
