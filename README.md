# Better Sodium (foundation build)

Independent, low-end-first Minecraft Java rendering mod for Fabric, Minecraft 1.21.11, Java 21.
Shaders are out of scope (a separate future project, "Better Iris", will handle them).

## Honest status

| Area | Status |
|---|---|
| Gradle/Loom project, `fabric.mod.json` | Written, **NOT built** (no Fabric Maven access where this was made) |
| Hardware detection (cores, heap, RAM, GL strings) | Written; pure-Java parts tested |
| Low-End Mode tier + thread recommendation | Written and tested; thresholds are **unbenchmarked heuristics** |
| Config (`better-sodium.properties`) | Written and tested (round trip, garbage input, clamping) |
| Report file (`config/better-sodium-report.txt`) | Written, **untested in game** |
| Options screen (`ui/`): Sodium 0.8 layout in red, pages General / Quality / Performance / Advanced / Particles | Written; 9 tests pass against a fake painter; previews in `docs/ui-*.png` (stand-in font, not Minecraft's) |
| Live options on that screen | Vanilla video settings (render/simulation distance, brightness, GUI scale, fullscreen, VSync, max FPS, attack and autosave indicators, particles, smooth lighting, biome blend, entity distance and shadows, mipmaps) plus Better Sodium's own config (chunk update threads, Low-End Mode, startup report) |
| Explosion + Explosion Emitter particle toggles (Particles page) | Logic, config and UI tested. The hook (`mixin/ParticleEngineMixin`, one HEAD injection into `ParticleEngine.createParticle`) is **NOT compiled or run in game**: method name/signature are from memory. `defaultRequire=1` makes a wrong signature fail loudly at launch |
| Every other row (Clouds, Block Face Culling, Entity Culling, Persistent Mapping, other per-particle toggles, ...) | **Not implemented.** Shown struck through and unchangeable, with a tooltip saying so |
| Minecraft glue (`BetterSodiumScreen`, `GuiPainter`, `VanillaAdapter`, Video Settings swap in `BetterSodiumClient`) | Written, **NOT compiled**: written from memory of the 1.21.9+ input and GuiGraphics APIs and the Options accessors; expect small fixes |
| Benchmark harness (`FrameRecorder`, `FrameStats`, `tools/analyze_frames.py`, `docs/BENCHMARKING.md`) | Stats, recorder and analyzer tested (Java and Python agree on synthetic data). The per-frame hook (`MinecraftBenchMixin`) is **NOT compiled or run in game**; it is in a non-required mixin config so a wrong signature disables benchmarking instead of crashing |
| Rendering optimizations, mesher, culling, buffers, draw-call batching | **Not implemented.** See `docs/PERFORMANCE_AUDIT.md`: the current build is effectively vanilla rendering |

This jar does **not** improve FPS yet. It detects hardware and logs a report; nothing is applied to rendering.
It now has one small Mixin (particle hiding). Everything else is Mixin-free.

## Before the first build

1. Check `gradle.properties` against https://fabricmc.net/develop. The loader, Loom and Fabric API versions
   came from third-party 1.21.11 projects, not official metadata.
2. Mappings are Mojang official mappings (`loom.officialMojangMappings()`). Switch to Yarn in `build.gradle` if you prefer.
3. Build: install Gradle, run `gradle wrapper`, then `./gradlew build`.
   Or push to GitHub: `.github/workflows/build.yml` builds with Java 21 and uploads `build/libs/better-sodium-1.21.11.jar`.

## Options screen

Replaces the vanilla Video Settings screen (no Mixins: it swaps the screen on the client tick). Layout follows
screenshots of Sodium 0.8.14: logo and page tabs on the left, option rows on the right (reset arrow when a value
is not default, checkboxes, struck-through unavailable rows, scrollbar), floating tooltips, Apply / Done.
It is an original implementation with a red accent, not a copy of Sodium's code or assets.
Rows for features Better Sodium does not have yet are struck through and inert; as a feature gets built, replace
its `DisabledOption` in `ui/PageCatalog.java` with a real option. Recolor everything in `ui/RedTheme.java`.

## Layout

- `core/` pure Java, no Minecraft imports, unit-tested (`src/test`)
- `ui/` pure-Java options screen logic and theme, unit-tested
- `client/` Fabric entrypoint and the thin Minecraft glue

## Next (see roadmap)

Phase 0: decompile 1.21.11 and confirm the render pipeline. Phase 1: benchmark harness and Vanilla/Sodium baselines.
Phase 3: scheduler and chunk meshing.

No license has been chosen. Add one before publishing.

## Rendering engine plan

See `docs/RENDERING_ARCHITECTURE.md` (research, architecture, task list, proposed Task 001) and `docs/PERFORMANCE_AUDIT.md`.
