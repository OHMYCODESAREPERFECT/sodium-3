# Performance audit: Better Sodium (2026-12-01)

## Reported results (user's first benchmark; uncontrolled)
| Test | Sodium | Better Sodium |
|---|--:|--:|
| Small window | 230-450 FPS | 120-150 FPS |
| Fullscreen | 49-115 FPS | 39-90 FPS |
| Fullscreen stability | better | more frequent drops |

## Finding 1: the audited build contains no rendering code
Source audit of the current project (23 Java files, about 1,160 lines). A search for chunk rendering, GL calls,
buffers, threads, locks and renderer classes returns nothing. The runtime hooks are exactly three:
1. a client-tick handler (screen swap, benchmark clock) - a few comparisons per tick,
2. a one-time hardware report at client start,
3. one Mixin on `ParticleEngine.createParticle` that returns early for hidden explosion particles
   (one pointer comparison per particle spawned).

There is no chunk meshing, no buffer management, no draw-call batching, no culling, no scheduling.
Consequently there are no chunk-rendering, draw-call, buffer, thread or occlusion bottlenecks IN Better Sodium to fix:
the mod does not perform those operations. Rendering is done entirely by vanilla.

## Finding 2: what the numbers most likely mean
Sodium replaces vanilla's chunk renderer. Better Sodium currently does not. A Better Sodium vs Sodium run is therefore
very likely a vanilla vs Sodium comparison, and the gap (about 2-3x in a small window, 1.2-1.3x in fullscreen) is
consistent with that. Fullscreen narrowing the gap is typical when the GPU or fill rate, not the CPU, becomes the limit.
This is an inference: it has not been confirmed with a controlled run, and I could not run Minecraft here.

Alternatively the benchmarked jar was a different build than the source I wrote in this chat. I cannot audit a jar or
source I have not seen. If so, please share its source.

## Finding 3: cost of the code that does exist
Negligible by inspection, but unmeasured. Candidates to verify with the new harness: the tick handler (one
`System.nanoTime`, one `isModLoaded` lookup per tick while on the Video Settings screen only) and the particle
mixin. Neither can explain a 2x frame-time difference.

## What Sodium does that Better Sodium does not (general knowledge; NOT verified against Sodium's source)
- Builds chunk meshes off the main thread into compact packed vertex formats, so less memory traffic and less GC.
- Stores chunk geometry in large shared per-region GPU buffers and issues few, batched draw calls instead of many
  per-chunk calls, which cuts CPU time in the driver.
- Culls whole sections with a visibility graph plus frustum tests so hidden terrain is never drawn.
- Avoids per-frame allocations in the hot path.
Each of these is a separate, large piece of work (planned Phases 3-5 in the roadmap).

## What was changed in this pass (and what was not)
Changed: added measurement only (frame recorder, stats, analyzer, protocol). No performance optimization was
implemented, because there is nothing real to optimize yet and a "fix" without a measured baseline would be a guess.

## Next steps, in order
1. Confirm which jar was benchmarked (and whether Sodium was installed).
2. Re-run with the harness: `vanilla`, `sodium`, windowed and fullscreen, 3 runs each, plus Spark profiles.
3. Phase 0: generate the 1.21.11 sources (`./gradlew genSources`) and confirm how chunk rendering is structured
   (the render-pass/GPU-device abstraction and section rendering classes).
4. Phase 3 (off-thread meshing and scheduling) then Phase 4 (region buffers, batched draws, culling), measuring after each.
