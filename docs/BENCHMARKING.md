# Benchmarking protocol

Goal: numbers that can be trusted. Short FPS peaks are not results.

## What gets measured
Better Sodium contains a frame recorder (benchmark-only, off by default). It stores the time between
consecutive frame starts for N seconds after a warm-up, then writes `config/better-sodium-bench/bench-<label>.csv`
(one frame time in ms per line) and a `.txt` summary: frames, average FPS, 1% low, 0.1% low, p50/p95/p99/max
frame time, stutter count (frames slower than 2x the median), GC collections and GC time during the run,
heap use. No allocation happens while recording.

Not measured in-mod: CPU and GPU usage. Record those with an external tool (Task Manager / HWiNFO / GPU-Z)
during the same run, and use `/spark profiler` (Spark mod) to see where the render thread spends time.

## Configurations to compare (the recorder lives in the Better Sodium jar, so it is installed in all of them)
| Label | Mods |
|---|---|
| `vanilla` | Fabric API + Better Sodium jar (it currently adds NO rendering optimizations, so this is effectively vanilla) |
| `sodium` | Fabric API + Sodium + Better Sodium jar (Better Sodium leaves the Video Settings screen to Sodium) |
| `bs` | Fabric API + Better Sodium jar, once it has real rendering features |

## Controlled conditions
- Same machine, same GPU driver, plugged in, high-performance power plan, background apps closed.
- Same world seed, same spot: `/tp @s <x> <y> <z> <yaw> <pitch>`; `/time set noon`; `/gamerule doDaylightCycle false`;
  `/weather clear`; `/gamerule doWeatherCycle false`. Let chunks finish loading before the run (the warm-up covers this).
- Identical video settings in every run (render distance, simulation distance, graphics, VSync **off**,
  max framerate unlimited, GUI scale, FOV). Copy `options.txt` between instances.
- Identical JVM arguments and heap (e.g. `-Xmx4G`), same Java build.
- Windowed (fixed size, e.g. 1280x720) and fullscreen are SEPARATE series.
- At least 3 runs per configuration, alternating the order (sodium, vanilla, sodium, vanilla...). Report the median run.
- Add a moving scene later (constant-speed flight) because static scenes hide chunk-update and culling costs.

## Launch arguments
```
-Dbettersodium.bench=60 -Dbettersodium.bench.warmup=20 -Dbettersodium.bench.label=sodium-fullscreen-run1
```
Join the world and stand still; recording starts after the warm-up and the game logs "Benchmark finished".

## Comparing
```
python3 tools/analyze_frames.py vanilla-run1.csv sodium-run1.csv bs-run1.csv
```
The first file is the baseline; the table shows avg FPS, 1% / 0.1% lows, p50 / p99 / max frame time, stutter count
and percentage deltas.

## Caveats
- The frame hook (`MinecraftBenchMixin`, `Minecraft.runTick`) is unverified against 1.21.11. If it does not apply,
  the log says "no frames were seen" and nothing is recorded; the game still runs normally.
- Frame time includes buffer swap and any driver waits. That is intended (it is what the player feels), but it means
  GPU-bound and CPU-bound frames look the same; use the profiler to tell them apart.
