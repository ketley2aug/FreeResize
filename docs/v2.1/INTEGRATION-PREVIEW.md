# Temporary integration preview — not a merged release

All four milestones passed independent build/test pipelines. This separate branch combines their changes to make it possible to test the isolated variants and a combined preview during one hardware session. It does **not** accept or merge the draft PRs into develop/v2.1, main or milestone-e. Official signing and releases remain unchanged.

Integrated coordination: bottom dock holds Android Home Screen and Saved Workspaces; long-press fallback retains App actions and Workspace Dock; dropdown and move handle remain app-specific, while workspace locking applies to window moves. Named workspace restore attaches native toolbars for new slots and reuses existing sessions. Tips describe both toolbars/dock and the guide. All independent JVM suites are retained.

Use tools/v21-test.sh from this branch to download pinned milestone artifacts. `--install` additionally installs them on a single authorized V1231; `--preview RUN_ID SOURCE_SHA` also includes the verified integrated artifact. It never uninstalls or clears data. Do not run the official app and development variants simultaneously. CI signing keys are disposable; if updating an existing signed variant fails, stop and report, never uninstall to bypass mismatched signing.

Safety: open issue #10 remains; avoid the documented high-load media workload. Use light apps. Test pointer/keyboard routing, per-window actions, scroll and layout across the two glasses and their supported modes, workspace save/restore and global skip/revisit. No physical verification yet. Do not publish a stable build.
