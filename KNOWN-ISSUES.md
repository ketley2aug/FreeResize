# FreeSize 2.1.0 limitations

> **Thermal warning.** The Neckband reported severe throttling and a skin sensor reading near 55 °C during three-window media activity at 1920 × 2160. Avoid this workload. Stop use if hot and let the device cool. [Issue #10](https://github.com/ketley2aug/FreeResize/issues/10) remains unresolved.

* Android can redirect a launch, restrict multiple resumed activities, pause media, move a pre-existing task, or block capture of protected content. A successful launch command cannot prove correct rendering. No DRM workarounds. Only one activity per package is offered. Restart uses Android's package stop and relaunch and can interrupt other activity in that package.
* Android 13 sometimes delivers keys to a virtual display before the host sees them. Physical Home, Back, learned shortcuts, keyboard and media handling need device-specific checks. A system navigation strip can reduce the usable viewport.
* A full-size window may cover all accessible black space. Set a hotspot or remote menu key before using that size. Freeform rejects overlapping drops. An oversized window may require panning before a new placement.
* Workspace restore relaunches available activities. It cannot recover arbitrary app state. Restoration is opt-in and separate between Dev and stable. Reconnect or Android process death may require a relaunch. The active task can change when a hosted app navigates away.
* Three surfaces increase memory and decoder demand. Reduce size or close an app if playback stutters. Long-running thermal load and multiple simultaneous media streams remain unverified.
* Development builds use independent test certificates. CI artifacts cannot update a local Dev build signed with another key. Keep stable installed. The isolated Polish upgrade fixture passed; an official 2.1.0 in-place upgrade has not yet been device-tested.

## Open thermal investigation

At 1920 × 2160 with three 1440 × 810 virtual displays and media activity, Android reported severe throttling. The test was stopped. Extended stability has not passed. Owner authorized completing 2.1.0 with this known limitation recorded; thermal validation remains open. Keep Android thermal protections enabled and use fewer/lighter apps rather than repeating this workload. See HARDWARE-VALIDATION.md for measurements and scope. The isolated update test cannot establish official signing compatibility on its own.
