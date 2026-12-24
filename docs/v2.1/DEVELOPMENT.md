# FreeSize 2.1 — parallel development

Base: official v2.0.0-beta.1 tag (25c05e0f006719b9d119f5192c7a9bb961c84e72).
The already-released APK is 148,812 bytes. Keep native Java/Android views; no new heavyweight UI libraries, bundled media, live blur, continuous hidden UI animation or unnecessary virtual-display allocations. Target at most 250 KiB for the APK; CI warns beyond that target and rejects above 300 KiB pending explicit review.

| Branch | Deliverable |
| --- | --- |
| develop/v2.1 | Shared build foundation and accepted integration |
| feature/v2.1-a | Per-window toolbar, aspect ratio selection and direct window controls |
| feature/v2.1-b | Workspace dock, Android Home Screen, visual navigation/layout controls |
| feature/v2.1-c | Named saved workspaces and nonbreaking library improvements |
| feature/v2.1-d | Beginner-friendly language, Global Settings and opt-out tips/guide |

All four milestone APKs must use distinct dev-only package IDs. CI compiles and runs regression tests independently; no protected signing job/secrets are used. Preserve official com.freesize.app and its certificate so existing installations can eventually update in place. Do not edit main, milestone-e, previous tags or releases. Do not merge the milestone PRs until wearer acceptance. Prepare a temporary integrated test candidate only after independent online acceptance, then test physically.

Preserve working app search, favourites, recents, automatic package refresh, app replacement, adaptive layouts, per-app preferences/custom ratios, independent virtual displays, controls, existing shortcuts/borders and startup restore. Keep maximum three hosted apps. No ADB or wearer involvement until APKs are ready. Test one FreeSize host at a time. Issue #10 remains an unresolved thermal release blocker; avoid the documented high-load media workload, stop if thermal warning or excessive heat, retain protections.

Terminology: Mouse Mode; Standard Mouse (not default); Smart Mouse; Touch Mode (existing default); D-pad Mouse Scrolling; Freeform; Global Settings; Android Home Screen (workspace dock); Guide & Tips, including persistent Skip all tips and explicit re-enable. Named workspace restore means app/layout settings, not arbitrary internal app state.

Branding: use FreeSize in all user-facing copy, artifacts and displays. Git repository was renamed from FreeResize to FreeSize, preserving history, releases, existing official identity and protection. Update local remotes and repository URLs only after the rename is verified. No new repository or APK package migration.
