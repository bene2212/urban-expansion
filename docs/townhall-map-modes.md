# Town hall map modes

The existing BlockUI `ZoomDragView` remains the 2D renderer. `CityMapState` separates
`TWO_D`/`THREE_D` from `BOOK`/`FULLSCREEN`. `CityMapController` hosts the same pane instances
in either layout, preserves the 2D center, and changes its minimum zoom only as needed to
cover the viewport. The 3D camera retains its focus and zoom across layouts. Escape returns
to the book before closing the screen. In 3D, Q/E rotate and F (or clicking active 3D) fits
the city. Mode buttons are brown pixel-style BlockUI controls with a golden active label.

## 3D foundation

`CityMapCamera` uses orthographic projection with an independent target, pitch, rotation,
zoom limits, viewport and bounds. X/Z bounds come from owned plots; the initial vertical
allowance is conservatively estimated from the town hall height. Fitting is explicit after
initialization, not continuously applied as the view changes.

`CitySceneRenderer` reads **loaded client chunks only**, and uses Minecraft's block model,
biome tint, lighting and fluid renderers. A separate depth-enabled `TextureTarget` caches
the image. The player camera and world `LevelRenderer` are never replaced. In book mode
the foreground book texture masks the rectangular image with its torn alpha edge.
`CityRenderTypes` keeps translucent geometry in this target even with Fabulous graphics.
Projection, modelview, fog, viewport and relevant GL state are restored after rendering.

The initial renderer incrementally inspects 128 columns per frame, examining the upper
32 blocks in each column. It caps the inspected radius at 160 blocks, retained exposed
blocks at 120,000 and target dimensions at 1024 pixels. Rendering is throttled to 10 Hz
when the camera or scene changes. Idle images are reused; loaded-world geometry is periodically
resampled. Large or distant areas outside that working set are not displayed yet.
Entities, particles, animated block-entity renderers, underground sections and server-side
chunk loading are intentionally excluded. 3D plot picking and marker/overlay passes are
extension points, not implemented in this foundation. 2D plot selection remains available.

`CityFluidVertices` applies the same world-to-camera transform to chunk-local water/lava
vertices. Missing client chunks are left empty rather than filled with invented terrain.
GPU targets and texture registrations are released when the book closes.

## Changes and checks

- `WindowPlotsPage`: mode controller, lifecycle and state handoff on existing plot selection.
- `CityMapController`, `CityMapState`: controls, fullscreen layout, mode/state separation.
- `CityMapCamera`, `CityMap3DPane`: independent camera and viewport input.
- `CitySceneRenderer`, `CityRenderTypes`, `CityFluidVertices`: bounded real block/fluid rendering.
- German/English language files: labels and camera help.
- `CityMapCameraTest`: projected drag direction, cursor-anchored zoom, limits, city fitting,
  and camera preservation on viewport resize.

Compile and run the existing tests with `gradlew compileJava compileTestJava test`.
In-game verification is still required for resource packs/shader compatibility, frame times,
book-edge clipping, and book/fullscreen interaction at multiple GUI scales. No runtime
verification is implied by successful compilation or the camera unit tests.
