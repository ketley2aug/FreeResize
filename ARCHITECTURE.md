# FreeSize 2 development audit

Baseline main and v1.5 coincide at 10ecbaa. Installed Android 13 V1231 code 6 matches the official certificate. A copy of the installed APK is held outside Git. Dev is isolated. The official beta replaces v1.5 in place. Android may reject a downgrade, so do not assume lossless rollback.

The device advertises a built-in 1080p display at 120/60/48 Hz and external HDMI at 90/60 Hz (90 active), default density 240. Display IDs are runtime values. Activity Manager supports targeted launch. Shizuku server is running and stable has permission. Chrome and Discord are installed.

The v1.5 host owns one SurfaceView and one shell service whose create call releases its previous display. The workspace gives each surface a distinct binder in the same service process. Use measured inset-adjusted stage bounds for sizing, Android view transforms for local pointer coordinates and display IDs returned by creation for injection. Keep canvas geometry independent of display allocation.

## Current implementation

DisplayWatch observes Android display changes and distinguishes HDMI by its reported name for diagnostics only. The external display may mirror the logical host. HostActivity sizes from measured stage bounds after padding and insets. Physical display modes stay under Android control.

Each Slot owns a SurfaceView, shell binder, runtime display ID and component. On surface loss it detaches the surface. The display can survive reopening the library. The worker serializes creation, launch and resize. Server-side injection targets the binder's own display. Removal releases that display. The process ends on host teardown.

Workspace compares candidate bounding rectangles using normalized overflow. Freeform stores pixel positions and resolves intersections. Pan, Fit and Maximize use view translations and scale with clipping by the stage. Android applies the inverse transform to view-local input. Events are rebuilt before display-targeted injection. Only the active profile processes keyboard and gesture translation. The menu and black stage consume their own gestures.

The v1.5 preference schema remains intact. New ws.* entries save workspace options, order, focus and offset. Freeform coordinates use per-component canvasX and canvasY keys. The isolated development package has independent preferences. A stable upgrade still needs migration testing.

## Selected-window placement and outlines

The position panel reads the selected rectangle relative to the visible viewport. In multi-app mode WindowPlacement considers the requested origin and the clear edges of neighboring rectangles. It chooses the closest collision-free candidate and commits the result to Freeform. Other windows stay in place. Single-app automatic layout retains the original normalized position preferences.

The existing transparent scrollbar layer draws an inset 1.25 dp stroke in screen coordinates after view scaling. The outline does not change any LayoutParams, Surface dimensions, display allocation, pointer transform or hit region. The shared preference ws.borders stores Off (0), While positioning (1, default) or Always visible (2). Temporary visibility follows panel visibility or the dragged slot through release or cancellation.
