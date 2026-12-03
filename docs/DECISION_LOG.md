# Native V1 design interview

Status: complete and confirmed by the user on 2026-09-23. Later changes are recorded in the last section, "Decisions after the review on 2026-11-30".

This file records the grilling session for [IDEA.md](IDEA.md). All thirty questions are answered and the user has confirmed shared understanding. The approved [specification](IDEA.md) and [implementation plan](IMPLEMENTATION_PLAN.md) carry the settled decisions into implementation. Historical unknowns below record what remained open during each round, with later answers resolving them.

## Round 1 decisions

| Question | User decision | Consequences |
| --- | --- | --- |
| Q1: Plan endpoint | Accept recommendation. Deliver the complete native application and Google Play submission readiness. Actual publication is separate. Optional press and social campaigns are excluded. | Include store assets, privacy information, signing readiness, release checks, and external account prerequisites. |
| Q2: Recovery and portability | Accept recommendation. No application backup, cloud backup, device transfer, import, or export for V1. Permanent loss risk is accepted. | Explain loss after uninstall, clearing storage, device loss, or unrecoverable corruption. Verify exclusions before making backup claims. |
| Q3: Undo duration | Accept recommendation. Five-second base with Android accessibility timeout adjustment. | The visible action and restore eligibility share one monotonic deadline. Background time counts. |
| Q4: Edit commit | Accept recommendation. Inline Save/Cancel, IME Done, and hardware Enter outside composition. Escape cancels. Focus loss neither commits nor discards. | Back, interruption, and restoration behavior need the next round. |
| Q5: Backward clock | Accept recommendation. Clamp update metadata against prior update and creation times. | Preserve actual sampled completion/award times and stored reward days. |
| Q6: Standby completion | Accept recommendation. Every changed completion fills available Active slots from oldest Standby todos using capacity after the award. | Document the explicit resolution of the reference context/code conflict. |
| Q7: LINK and COMBO | Override recommendation. Show the upcoming COMBO hint alongside LINK. | Remove LINK's suppression of COMBO. Settle hint details and narrow layouts. Reward values remain unchanged. |
| Q8: App instances | Accept recommendation. One MECHA//TODO window per Android user/profile. Further launches return to the existing instance. | Continue supporting resizing and split screen with other apps. Verify launch/lifecycle behavior without introducing competing composer drafts. |
| Q9: Theme | Override dark-only recommendation. Add an adapted light palette and match the device's light/dark setting. | Q12 resolves the initial wording ambiguity: branded palettes, no wallpaper-derived colors. Adapt contrast and splash acceptance. |
| Q10: UI languages | English-only application interface. | Keep text in Android resources and accept multilingual task text. Store language scope remains separate. |
| Q11: Post-Add keyboard | Accept recommendation. Successful touch Add dismisses the software keyboard. Hardware-keyboard entry retains focus. Failure keeps text and input interaction. | Use the initiating input on hybrid devices. |

## Baseline inherited from the reference

Keep the existing task model, text limits and normalization, reward constants, progression curve, ranks/designations, exact-once awards, retained XP after task deletion, capacity semantics, and deterministic ordering. Keep one task column, the approved badge geometry, no ready-screen product-name header, and progression in Settings.

Native exceptions approved above must be explicit. The reference checkout remains read-only. No application code has been changed in this interview.

## Design tree

| Branch | Settled prerequisites | Remaining decisions or verification |
| --- | --- | --- |
| Appearance | Branded light/dark palettes; automatic system mode; no wallpaper colors or extra theme control | Implement readable palette roles and matching splash backgrounds; preserve approved launcher art; verify both modes. No remaining theme-product choice identified. |
| Daily HUD | LINK coexists with one-away COMBO hints derived from actual upcoming reward ordinal | Implement wrapping and accessible announcements. Existing reward calculation stays fixed. No remaining hint-product choice identified. |
| Editing | Explicit Save/Cancel; guarded interruption; durable unfinished edit; restoration reveals the editor without opening the keyboard | Implement the accepted restoration and interruption matrix. No remaining editing-product choice identified. |
| Drafts | One app instance; no backup; composer and inline edit durable drafts; nonblocking logical draft failure; failed clearing warns but honors cancellation in memory | Finalize optional draft schema and race tests as engineering work. No remaining draft-product choice identified. |
| Restoration | One app instance; complete restoration matrix; durable edits take priority over list position | Verify rotation, same-task process restoration, fresh launch, missing target and Settings overlay without replaying actions. |
| Feedback and Undo | One offer; adjusted monotonic deadline; separate labelled Undo and ordinary feedback; deadline starts after committed offer even in background; eligible tap precedes writer wait | Verify timing, commit-order replacement and accessibility behavior. |
| Storage errors | Preserve authoritative data; explicit stale read-only view; accurate erase outcome; nonblocking draft-only logical failure; bad clock/numeric exhaustion reject only affected actions | Verify physical/logical failures through the real open and transaction paths. |
| Privacy | No backup/transfer/export; no analytics; https://stefan-karger.de/mecha-todo/privacy; mecha-todo@stefan-karger.de | Owner publishes the policy and activates the alias before submission. Draft final text from the verified release behavior and bundle an offline copy. |
| Google Play release | Free; all eligible countries; English UI/listing; ages 13+; current package/version retained; new personal publisher account; brand preferred wherever allowed | Owner registers/verifies account, provisions signing, runs the required closed test and obtains production access before submission. |
| Validation | Spec defines API/device/input/theme matrix and 1,000/10,000 and 10,000/100,000 todo/award fixtures | Provision named test configurations and record evidence during implementation. These are verification tasks, not pending product choices. |
| Final specification | All branches above resolved and shared understanding confirmed | IDEA and relevant launch/asset documentation reconciled; implementation plan prepared with dependencies, acceptance gates and owner prerequisites. Application implementation remains future work. |

## Audit findings

These findings come from read-only source, test, asset, and skeleton inspection.

- Standby promotion is implemented and tested, despite narrower wording in Web CONTEXT.md. Q6 resolves the native behavior.
- The raw backward-clock update defect is real. Q5 resolves it for Android.
- Web keeps LINK ACTIVE for the whole reward day, suppressing COMBO hints. Q7 explicitly changes that display behavior.
- The approved launcher background contains a gradient and corner accents. IDEA's "helmet only" gradient exception is inaccurate. Preserve the complete approved launcher family; app UI, badges, and splash background have separate rules.
- Press descriptions of procedural/pixel badges and a separate progression destination are stale. The approved reference already settles these facts.
- Asset README statements that no Android app module exists are stale. The app exists as a skeleton, while product asset integration is still missing.
- One Room composer row and multiple Activity instances would need an ownership contract. Q8 removes multiple app windows from V1's supported interaction model.
- Composer text has proposed durable storage, but inline edits currently disappear on process death. Explicit-save editing makes that difference user-visible.
- Optional draft cardinality and malformed draft behavior are unspecified. Healthy reset currently leaves no draft row, so absence must be valid if the proposed schema is kept.
- Known commits need distinct handling from later read failures, including confirmed erasure.
- Undo should follow successful deletion commit order. A deadline-eligible tap must not become ineligible merely because restoration waits for a database writer.
- Supported timestamps and valid fixed-width local dates have different ranges. An unsupported live clock must not be misreported as corrupt existing data.
- Exact platform/library behavior, high-end progression parity, and current Play requirements require verification evidence. A selected design is not proof that those checks have passed.

## Round 2 decisions

Round 2 is answered. The following records the user's explicit responses.

| Question | Decision | Accepted outcome or remaining fact |
| --- | --- | --- |
| Q12 | Branded themes or wallpaper-derived colors | Chooses A. Adapt branded light/dark palettes and follow the system automatically, with no extra theme setting. No wallpaper-derived colors. |
| Q13 | Interrupting a changed inline edit | Accepts recommendation. Keep it through Settings and section collapse. Back after IME dismissal, another Edit, or completion/deletion of the edited task requires Save, Discard, or Keep editing. Save continues only after success. Explicit Cancel/Escape remains intentional cancellation. Unrelated row actions remain usable. |
| Q14 | Unsaved inline edit after process death | Accepts recommendation. Persist the single unfinished edit as a draft, in addition to the composer. Restore the last successfully stored draft without committing its text. This changes IDEA's previous discard-on-process-death default. |
| Q15 | Optional draft failures | Accepts recommendation. Warn if draft persistence fails while keeping valid task operations available. A logically malformed optional draft does not block healthy authoritative data; preserve it pending explicit discard. Physical database corruption still blocks the app. |
| Q16 | Precise upcoming COMBO hint | Accepts recommendation. Show the one-away hint alongside LINK and derive it from the next actual reward ordinal, so valid ordinal gaps cannot promise a nonexistent bonus. This extends Q7 with an explicit display correction. |
| Q17 | Feedback while Undo exists | Accepts recommendation. Keep a clearly associated deletion/Undo control separate from the latest ordinary feedback. Other feedback never resets, hides, or queues the offer. |
| Q18 | Refresh and reset error outcomes | Accepts recommendation. Distinguish committed success from failed refresh. Mark stale views and block writes pending reload. Clear erased data from the UI after known committed erasure. A rolled-back reset preserves old data and typed drafts. |
| Q19 | Pricing | Free. No purchases or ads within the agreed product scope. |
| Q20 | Distribution countries | Accepts recommendation. All countries the owner's Play account permits, subject to actual distribution requirements. |
| Q21 | Intended audience | Overrides adult-only recommendation with teenagers and up. Record as 13-15, 16-17 and 18-and-over Play target groups; content rating is separate. |
| Q22 | Store languages | Accepts recommendation. English listing, screenshots, and release notes for V1. |
| Q23 | Public support and privacy endpoints | User will add a page to own domain stefan-karger.de, not created yet, and requests a fitting URL/page recommendation. Exact path and support address remain open. |
| Q24 | Play account and signing facts | User has a Google account configured as a developer account over ten years ago, has never released an app, and wants to use that account. Account activity/type/verification, app registration, and signing-key status have not been established. |

At the end of round 2, the release audit had verified the current official API, page-size and conditional personal-account testing statements in IDEA. It also identified the Health and Financial features declarations, including when the product has neither feature. Q25 through Q30 subsequently resolved the endpoints and account path. Owner-controlled signing setup remains an explicit implementation task, not an open product choice.

## Round 3 decisions

Round 3 is answered. The following records the user's explicit responses and supplied screenshot.

| Question | Decision or evidence | Accepted outcome |
| --- | --- | --- |
| Q25 | Public privacy and support endpoints | Accepts recommendation. Use https://stefan-karger.de/mecha-todo/privacy and mecha-todo@stefan-karger.de as a support alias. The owner publishes the page and enables the alias before submission. Q27's later brand preference also applies to the page heading where permitted. |
| Q26 | Existing Play account usability | User screenshot shows account closed for inactivity on 2021-10-20 and says it cannot be reactivated. This resolves the prior unknown: that account cannot be assumed usable. Plan a legitimate new registration; Q30 selects publisher type. |
| Q27 | Release identity | Prefer MECHA//TODO for store and launcher, using Mecha Todo only where special characters are disallowed. Accepts Stefan Karger as developer identity, stefankarger.mechatodo as application ID, initial version 1.0 and versionCode 1. Current Play metadata rules require the plain store-title fallback; launcher and in-app branding retain MECHA//TODO. |
| Q28 | Restored edit visibility | Accepts recommendation. Reveal the unfinished inline editor in the task's current section, loading enough history and scrolling it into view. Do not automatically open the keyboard. A restored Settings overlay stays above it. The editor takes precedence over normal disclosure and scroll restoration. |
| Q29 | Failed durable Cancel/Discard | Accepts recommendation. Honor cancellation in memory and permit the requested action to continue. Warn that the saved draft could not be cleared and may return after restarting. Do not claim durable deletion succeeded. |

## Derived closure rules

These rules apply the accepted decisions without adding features or asking the user to choose transaction mechanics.

- A restored edit reads the task's current status and saved text; a draft never restores an old task snapshot. An explicit Save retains the specified last-successful-write-wins semantics.
- A draft whose task no longer exists never recreates that task. Preserve the unresolved draft and show a nonblocking warning with explicit Discard.
- An occupied malformed or missing-target draft slot remains preserved until explicit discard. New input or another task's editor can remain in memory with the persistence warning. Composer and edit slots fail independently where possible; valid Add/Save still works without removing the protected record.
- Add and Save clear their matching valid draft atomically with the task change. Match by slot/task ownership, not exact raw text, because stored text may lag the current input. Do not silently clear protected malformed/unresolved records, including one in the submitted slot.
- Known successful Add clears its submitted in-memory composer text; known successful Save closes its editor even if refresh fails. Preserve only unrelated unsaved input in the stale read-only view, so already submitted text cannot be added again after retry.
- If Save commits but the requested completion/deletion fails, keep the saved text and report the failure of the second action. If the process dies between these operations, never replay the second action automatically.
- A known committed Save followed by a failed refresh enters the agreed stale read-only state and stops any pending continuation. The user can request the next action after reload.
- Full erasure confirmation explicitly includes composer and inline-edit drafts. This confirmation replaces the ordinary edit-discard guard. Cancelling erasure preserves both drafts.
- A rolled-back healthy reset preserves the tasks and in-memory drafts. A committed reset clears their display even if the subsequent refresh fails.
- Stale read-only mode preserves input but suspends task mutations and draft writes until successful reload. Retry and the already specified confirmed-erasure path remain available.
- Serialize draft writes with Add, Save, Cancel and reset. Reject obsolete queued writes so cleared text cannot reappear after a successful operation.

## Release facts checked on 2026-09-23

- "Teenagers and up" maps to the Play target groups 13-15, 16-17, and 18 and over. Content rating is a separate questionnaire. [Target audience](https://support.google.com/googleplay/android-developer/answer/9867159?hl=en)
- The special 12-testers/14-days rule is for personal accounts created after 2023-11-13. The user's screenshot now establishes that the older account is closed; its age gives a new personal registration no exemption. Production access requires an application after the test, not merely elapsed time. [Testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- The screenshot shows an inactivity closure, not a policy termination. Google permits a new developer registration after a dormant-account closure. Do not promise reuse of the same Google login or claim that Google's general policies never permit dormant-account reinstatement; this particular Console screen says reactivation is unavailable. [Enforcement process](https://support.google.com/googleplay/android-developer/answer/9899234?hl=en)
- New registration currently costs US$25 once. New personal accounts require identity and physical Android-device verification. Account type must match the real publisher. [Registration](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en), [device verification](https://support.google.com/googleplay/android-developer/answer/14316361?hl=en), [account types](https://support.google.com/googleplay/android-developer/answer/13634885?hl=en)
- Android launcher labels accept the brand as a string. Play metadata permits brand-name capitals but prohibits repeated special characters in the title; use the already authorized Mecha Todo store-title fallback. [Application label](https://developer.android.com/guide/topics/manifest/application-element#label), [metadata policy](https://support.google.com/googleplay/android-developer/answer/9898842?hl=en)
- Include actual package-registration and identity-verification status in submission checks. Play Console automatically registers new packages; do not create a separate developer-console account for this Play workflow. [Play registration](https://developer.android.com/developer-verification/guides/google-play-console)

## Session state

Rounds 1 through 3 are answered. Q30 is also answered: the user selects a new personal Google Play developer account. Include the current US$25 fee, identity/contact verification, eligible physical-device verification, required closed test and production-access application as owner-controlled release prerequisites.

No further product question was identified by the closure audit. The approved [specification](IDEA.md) incorporates all thirty answers and the derived engineering contracts. The user explicitly confirmed shared understanding. IDEA and the implementation plan now record the approved outcome. Application implementation, account creation, payment and publication have not begun.

The final engineering audit clarified that authoritative SQLite values require raw storage-class validation before typed Room mapping or aggregate queries. This enforces the already accepted malformed-data preservation contract; it does not add a product feature or a new user decision.

## Post-approval review on 2026-11-30

An editorial review of all specification, plan, brief and agent documents changed no product decision. It made these corrections:

- Moved this log from the ignored `.scratch/` directory to `docs/` so committed links resolve in a fresh clone. `.scratch/native-v1-design/spec.md` is now a pointer to IDEA instead of a second copy.
- Pointed `AGENTS.md` and `docs/agents/domain.md` at IDEA as the Android authority, with the Web context as the fallback. They previously sent agents only to the Web context, which still says "browser-local" and suppresses COMBO behind LINK.
- Added a consolidated register of Web V1 differences and a user-facing copy inventory to IDEA section 13 and section 9. The inventory marks Android-only messages that still need approved wording.
- Made the progression arithmetic concrete: `roundToLong()` and computed bounds showing that every needed threshold fits in `Long`. The review first recommended `StrictMath`; ticket 04 measured that `Math.pow` matches the Web fixture and `StrictMath.pow` does not, so IDEA now says `Math`.
- Added on-fill color pairs computed from the approved palette, the missing Web test files in the parity table, and the Android 12+ target condition on the device-transfer backup note.
- Added a release-variant R8 decision and a proposed vertical ticket breakdown to the implementation plan.
- Fixed contradictions in the store brief: a full Active section at a high rank holds 14 to 16 tasks rather than 8, a seed task conflicted with the brief's own "no medical subjects" rule, and asset paths differed between sections.

Simplification candidates that would change approved behavior were reported to the user rather than applied.

## Decisions after the review on 2026-11-30

The user answered the review's simplification candidates and changed the publisher account type.

| ID | Decision | Consequence |
| --- | --- | --- |
| R1 | Accept the recommendation: a malformed draft row, or an edit draft whose task no longer exists, is treated as absent | Replaces the protection part of Q15 and the related closure rules. No warning, no "Discard saved draft" action, no protected slot in Add/Save; the next write to the slot replaces it. The draft-save failure warning from Q15 and the failed-discard warning from Q29 stay. A missing target is still never recreated. |
| R2 | Remove tests with two contending repository connections and the bounded retry on uniqueness races | One process, one Room instance and one window leave no second writer. A uniqueness violation rolls back the transaction and reports a write failure. |
| R3 | Accept the recommendation: no read-only stale view | Replaces the stale-view part of Q18. A failed read shows the blocking LocalDataProblem screen; after a known commit it says "Task saved. Reload the lists." Submitted input stays consumed, unrelated input stays in memory, and erase outcomes remain accurate. |
| Q31 | Publish through a new organization Play developer account for the owner's business instead of a personal account | Replaces Q30's account type. Requires a free D-U-N-S number (up to 30 days), a legal name and address matching Dun & Bradstreet, official phone, website and trader status. The 12-tester, 14-day closed test and the physical-device verification no longer apply. Google shows the legal name, D-U-N-S number, address, developer email and phone on the listing. The legal organization name and the public developer email are still to be confirmed. |

The copy proposals in IDEA section 9 remain drafts until the user approves them.

## Scope additions on 2026-11-30

The user added these goals to V1 and supplied the contact details. Q10 (English-only interface) and Q22 (English-only store material) are replaced by Q32 and Q36; Q25's privacy URL and support alias are replaced by Q33 and Q34.

| ID | Decision | Consequence |
| --- | --- | --- |
| Q32 | The app ships in English and German. English is the default; a device set to German shows German automatically | The user asked for one JSON/TS translation file per language. Android string resources (`values/strings.xml`, `values-de/strings.xml`) are the idiomatic equivalent: the system picks the file from the device language, falls back to English, and lint reports missing translations. No custom loader. Android 13+ also offers the per-app language setting through the generated locale config. |
| Q33 | Email roles: `support@stefan-karger.de` public, `play@stefan-karger.de` Play Console login (alias of kontakt@), `kontakt@stefan-karger.de` non-public account contact | `support@` appears in the app, both policy pages and the Play listing as developer email. |
| Q34 | Privacy pages follow the site's existing n8n pattern, in both languages | English `https://stefan-karger.de/en/apps/mecha-todo/privacy-policy/` (entered in Play Console) and German `https://stefan-karger.de/apps/mecha-todo/datenschutz/`. Google sets no language requirement; both exist because the app is bilingual. |
| Q35 | GitHub Actions with changesets build and publish releases | Checks on every push; changesets open a "Version Packages" pull request; merging it builds the signed App Bundle and APK and creates a GitHub Release with notes. Play requires App Bundles for new apps, so the APK serves GitHub only. GitHub adds source archives itself. An optional step uploads the App Bundle to the Play internal track; production stays manual, and the first upload must be manual. The `package.json` version drives versionName, and versionCode = major × 1,000,000 + minor × 1,000 + patch. |
| Q36 | Store listing, screenshots and release notes in English (default) and German | Play supports translated listings with localized graphics (de-DE). German screenshots come from the app running in German. |

Open sub-decisions: whether base rank names are translated into German, and which key signs the GitHub APK (see IDEA section 14). German copy needs owner approval like English copy.

## Answers on 2026-11-30, part 3

| ID | Decision | Consequence |
| --- | --- | --- |
| Q37 | German uses translated base rank names | Kadett, Spezialist, Feldwebel, Leutnant, Hauptmann, Major, Oberst, General, Marschall. Designations Alfa through Zulu, LINK, COMBO, XP and LV stay the same in both languages. |
| Q38 | The owner creates the app signing key and hands it to Play App Signing; CI signs the App Bundle and the GitHub APK with it | GitHub and Play installs share one signature and can update each other. The key lives only in the owner's password manager, an offline backup and GitHub Actions secrets. |
| Q39 | Publisher is the owner's registered small trade (Kleinstgewerbe, sole proprietorship) | Legal name Stefan Eideloth-Karger in Dun & Bradstreet, the payments profile, the Impressum and the privacy policy; Stefan Karger as the store display name. |
| — | The English copy proposals in IDEA section 9 are approved | German translations follow with each ticket. |
| — | The 18-ticket breakdown in the implementation plan is approved | Tickets are written to `.scratch/native-v1-design/issues/`. |
| — | `.scratch/` is version-controlled | Removed from `.gitignore`; tickets and their status history are committed. |

## Change on 2026-12-01

| ID | Decision | Consequence |
| --- | --- | --- |
| Q40 | Every Settings section after Progression (Device-local data, Privacy policy, Support, Versions, Erase local data) is collapsible, closed by default, with a rotating chevron marker | Requested by the owner after reviewing the ticket 12 screenshots, so all Settings sections are visible at a glance. Progression stays open. The open state is saveable presentation state. Web V1 shows the sections open; this is a native difference. |
| Q41 | Square corners (radius 0) everywhere instead of Material’s rounded defaults and Web V1’s 2 px | Requested by the owner after reviewing the API 26 screenshots: the terminal/mecha look has no rounded buttons or fields. The theme maps every Material shape size to zero radius; buttons set a rectangle shape. Only the checkbox keeps Material’s fixed 2 dp corner. |
| Q42 | Google Play's "automatic protection" stays off | Decided by the owner on 2026-12-03 when creating the app. It would inject an installer check into the Play build and steer installs from other sources to Google Play, which conflicts with the GitHub APK, and add unaudited code that may contact Google services, which conflicts with the offline and no-tracking promise. A free app without purchases has nothing to protect this way. |
| Q43 | Store graphics: screenshots in style "C" (headline and text on top, the real screenshot offset in front of a violet block), alternating dark and light in the order focus, XP, rank, Standby, LINK, privacy; feature graphic "F2" (name and tagline on violet, real dark screenshot) with the green line | Chosen by the owner on 2026-12-03 from a side-by-side comparison; headline and subtitle copy in both languages approved. Generated by `docs/store/capture.sh` and `docs/store/compose.mjs` from seeded, valid data. |
