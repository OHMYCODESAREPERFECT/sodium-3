# Better Sodium rendering engine: research, architecture and task plan

Date: 2026-12-01. Status: research and design only. No rendering code has been written yet.

## 1. Repository check (not done: no repository URL available)
I have no access to your GitHub repository (no URL was given), so I could not compare it with the benchmarked ZIP.
Please send the URL, or run these in your clone:

```
git ls-files | grep -E "ui/|mixin/|FrameRecorder|PageCatalog|ParticleVisibility" || echo "ORIGINAL-ZIP-ONLY"
git log --oneline | head -20
```
If the grep prints files, the repo is NEWER than the ZIP you benchmarked (the original ZIP had only `core/`, `client/BetterSodiumClient`,
config, tests and build files: no `ui/`, no `mixin/`). Either way both versions contain no chunk-rendering code
(see PERFORMANCE_AUDIT.md), which matches your benchmark.

## 2. Research findings
Sources: public source of Sodium branch `1.21.11/stable` (commit 950cce4), Fabric API branch `1.21.11` (commit 28e4019),
public Minecraft javadoc mirrors. I read structure, class and method names and import lists to learn the interfaces. I did not
copy implementation. Sodium is under the PolyForm Shield 1.0.0 license, which restricts competing products; keep the
clean-room approach and get legal advice before distributing. (I am not a lawyer.)

### 2.1 Facts about Minecraft 1.21.11 rendering (verified from those sources)
| Fact | Evidence |
|---|---|
| Vanilla `LevelRenderer` runs `renderLevel(GraphicsResourceAllocator, DeltaTracker, boolean, Camera, Matrix4f x3, GpuBufferSlice, Vector4f, boolean)`, which calls `cullTerrain(Camera, Frustum, boolean)` and `prepareChunkRenders(Matrix4fc, x, y, z)` | Sodium's mixin targets |
| Vanilla hands chunk draw data around in a `ChunkSectionsToRender` object | `prepareChunkRenders` return type |
| Dirty tracking entry points: `setSectionDirty(x,y,z,important)`, `setSectionDirtyWithNeighbors`, `setBlockDirty`, `setBlocksDirty`, plus `allChanged`, `setLevel`, `needsUpdate`, `countRenderedSections`, `isSectionCompiledAndVisible` | Sodium overwrites these |
| Rendering goes through blaze3d: `com.mojang.blaze3d.opengl.GlDevice`, `GlStateManager`, `GlTexture`, `RenderTarget`, `GpuSampler`, `GpuBufferSlice` | imports in Sodium's draw path |
| Vanilla provides `net.minecraft.client.renderer.chunk.VisGraph` (section connectivity) and `ChunkSectionLayer` | Sodium's mesher imports them |
| `ResourceLocation` was renamed `net.minecraft.resources.Identifier` | Sodium imports |
| Screen input uses event objects: `KeyEvent`, `MouseButtonEvent`, `CharacterEvent` in `net.minecraft.client.input`; `GuiGraphics`, `Font` unchanged names | Sodium imports and overrides |
| `Minecraft.runTick` still exists and is a valid injection target (HEAD and RETURN) | Sodium injects it |
| Fabric API: `ClientTickEvents.END_CLIENT_TICK` and `ClientLifecycleEvents.CLIENT_STARTED` exist | Fabric API source |
| Fabric Rendering API: only ONE renderer plug-in may register (`Renderer.register`, second registration throws). Indigo registers itself unless some mod declares the custom value `"fabric-renderer-api-v1:contains_renderer"` in `fabric.mod.json` | `RendererManager`, `IndigoMixinConfigPlugin` |
| Modded block models are emitted through `FabricBlockStateModel.emitQuads(QuadEmitter, BlockAndTintGetter, BlockPos, BlockState, RandomSource, Predicate<Direction> cullTest)`; an emitter comes from `Renderer.get().mutableMesh().emitter()` | Fabric API source |
| `ParticleEngine` was restructured (`createParticleGroup`, `ParticleGroup`); particle providers now take a `RandomSource` | Fabric API source |

### 2.2 How Sodium is organized (structure only)
Packages under `render/chunk`: `compile` (with `executor`, `pipeline`, `tasks`, `buffers`, `estimation`), `occlusion`, `region`, `terrain`
(with `material`), `translucent_sorting`, `tree`, `vertex` (with `format`), `data`, `lists`, `map`, `shader`. A separate `gl`
package wraps raw OpenGL (arenas, buffers, vertex arrays, sync). A separate `frapi` module implements the Fabric Rendering API.
Roughly 75 Mixins hook the game. Lesson: the work splits into visibility, meshing, GPU memory, drawing, translucency, threading
and API compatibility, and each of those is large.

### 2.3 Still unverified (needs decompiled 1.21.11 sources)
`SectionRenderDispatcher` and section compile internals, `ChunkSectionsToRender` fields, how vanilla's `VisGraph` result is stored per
section, vanilla's chunk vertex format, exact `ParticleEngine.createParticle` presence in 1.21.11, the vanilla `VideoSettingsScreen` class path.

## 3. Independent architecture
Principles: flat primitive arrays in hot paths; no per-frame allocation; pure-Java cores that can be unit-tested without Minecraft;
a thin Minecraft glue layer; every stage can be switched off, falling back to vanilla.

```
render/section     SectionGrid: flat arrays indexed by local section index (flags, connectivity, region slot, state generation)
render/visibility  Frustum + connectivity traversal -> int[] visible sections (preallocated, epoch-stamped visited set)
render/mesh        Vertex format, quad encoder, mesher, mesh result (pooled off-heap buffers)
render/sched       Worker pool, prioritized job queue, generation tokens to drop stale jobs, per-frame upload budget
render/buffer      Region arena allocator (suballocation, free list, defrag by copy)
render/draw        GL backend wrapper, per-region batched draws per pass, translucency sorting
render/compat      FRAPI bridge, block-entity and mod hooks, kill switch, compatibility detection
render/mc          ONLY place that touches vanilla classes and Mixins
```
- **Visibility (render thread):** frustum test plus connectivity traversal from the camera section, using vanilla's `VisGraph` data so
  hidden caves stay hidden. Cached when the camera section and view are unchanged.
- **Meshing (worker threads):** snapshot of the section and neighbors, thread-local scratch buffers, compact vertex format
  (target at most 20 bytes per vertex; exact layout decided in Task 002), baked ambient occlusion and light.
- **Scheduling for low-end CPUs:** worker count from the Low-End Mode recommendation (2 to 4 core machines leave a core for the render
  thread), jobs ordered by visibility then distance, stale jobs dropped by generation counter, in-flight cap, no `synchronized` in
  hot paths (lock-free queues).
- **GPU memory (UHD 630 shares system RAM):** per-region arena buffers sized from a memory budget; uploads limited per frame to avoid
  bandwidth spikes; baseline needs only OpenGL 3.2 (`glMultiDrawElementsBaseVertex` with one shared quad index buffer), so no
  dependence on newer extensions; extensions only as optional upgrades after measurement.
- **Drawing:** one batched draw per region per pass (solid, cutout, translucent), in vanilla's pass order for visual correctness.
  State is kept consistent with vanilla through `GlStateManager`.
- **Vanilla integration:** the same small set of `LevelRenderer` entry points listed in 2.1, behind a switch; vanilla path stays as a fallback.
- **Memory:** pooled buffers and snapshot arrays, bounded budgets with eviction by distance, no boxing, off-heap mesh storage.

## 4. Compatibility decisions
- **Sodium and Better Sodium are mutually exclusive** (both replace the chunk renderer). Declare `breaks: sodium` in `fabric.mod.json`.
- **Fabric Rendering API:** two routes, decided in Task 008 after verification:
  (a) keep Indigo as the registered renderer and consume modded model quads via `Renderer.get().mutableMesh()` into our vertex format
  (lower risk, works with FRAPI mods); (b) implement our own `Renderer` and declare `fabric-renderer-api-v1:contains_renderer`
  (large: Sodium needs about 30 classes for this).
- Shaders: not supported (Better Iris). Do not touch shader pipelines.
- Known risks: ImmediatelyFast, Entity Culling and Lithium overlap hooks; connected-texture mods rely on model emission; block-entity
  and particle timing for PvP overlays.

## 5. Task list (one at a time; build, test and benchmark after each)
| # | Task | Verifiable result |
|---|---|---|
| 000 | Environment and CI proof on your machine: build the jar, fix glue compile errors, run `genSources`, send me key decompiled classes | Jar builds in CI; list of verified API signatures |
| 001a | Section grid + visibility traversal, pure Java, no Minecraft | Unit tests; zero steady-state allocation; timing printed |
| 001b | Shadow mode: feed vanilla visibility data, compare to vanilla visible-section count, log CPU cost; no drawing | Matching counts; overhead logged |
| 002 | Vertex format + quad encoder (pure) | Golden-byte tests |
| 003 | Region arena allocator (pure) | Property tests for fragmentation and reuse |
| 004 | Mesher in shadow mode on worker threads | Quad counts match vanilla; allocation and CPU measured |
| 005 | GL backend + upload path; draw ONE region behind a flag | Pixel-diff vs vanilla on a fixed scene |
| 006 | Batched opaque and cutout drawing behind a flag | First real FPS and frame-time comparison |
| 007 | Translucent pass and sorting | Pixel-diff on water and glass scenes |
| 008 | Block entities and FRAPI compatibility | Modded model test scenes |
| 009 | Scheduler tuning with Low-End Mode | Frame-time stability on a low-end PC |
| 010 | Memory pass: pools, budgets, GC check | GC time per run from the recorder |
| 011 | Compatibility matrix, kill switch, fallbacks | Documented limitations |

## 6. Proposed Task 001
Task 001a (can be written and fully unit-tested here): `SectionGrid` and `VisibilityTraversal`.
- `SectionGrid`: ring of sections around the camera; parallel primitive arrays for flags (loaded, empty, built), 15-bit face-pair
  connectivity, and an epoch-stamped visited array so nothing is cleared per frame.
- `VisibilityTraversal`: breadth-first expansion from the camera section using a preallocated int queue; a neighbor is entered
  only if it is in range, passes the frustum test (an interface, so tests need no Minecraft), and the connectivity of the section
  we are leaving allows the path from the face we entered to the face we exit; never steps back toward the camera on an axis.
  Empty sections count as fully connected; not-yet-built sections count as open so terrain does not pop.
- Output: a preallocated `int[]` of visible section indices plus a count.
- Tests: open air (all in frustum are visible), a wall (sections behind it hidden), a winding tunnel (connectivity), frustum culling,
  range limit, camera at a section boundary, and a loop of 10,000 traversals asserting no per-frame allocation.
- Acceptance: tests pass here; CI builds; no change to what the game renders. Any timing from this sandbox is NOT a UHD 630 result.
Task 001b needs the vanilla details from Task 000, so it follows after.

## 7. Working constraints
I cannot compile against Minecraft here (no access to Mojang or Fabric Maven from my sandbox). So each task has a pure-Java core
that I test here, plus thin glue that your CI compiles; send me CI errors and decompiled classes to close the gap.
No performance claim will be made without harness numbers from your hardware.
