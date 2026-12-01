#!/usr/bin/env python3
"""Compare Better Sodium benchmark CSVs (one frame time in ms per line, header 'frame_ms').

Usage: python3 analyze_frames.py baseline.csv other1.csv other2.csv ...
The first file is the baseline; deltas are shown against it. Uses the same definitions as
FrameStats.java: low N% = average FPS over the slowest N% of frames; stutter = frame > 2x median.
"""
import math, sys, os

def load(path):
    with open(path) as f:
        rows = [l.strip() for l in f if l.strip()]
    if rows and rows[0] == "frame_ms":
        rows = rows[1:]
    return [float(x) for x in rows]

def pct(asc, p):
    i = max(0, min(len(asc) - 1, math.ceil(p * len(asc)) - 1))
    return asc[i]

def low(asc, frac):
    k = max(1, math.ceil(len(asc) * frac))
    return 1000.0 / (sum(asc[-k:]) / k)

def stats(ms):
    asc = sorted(ms)
    total = sum(asc)
    med = pct(asc, 0.5)
    return {
        "frames": len(asc), "avg": len(asc) / (total / 1000.0), "low1": low(asc, 0.01), "low01": low(asc, 0.001),
        "p50": med, "p95": pct(asc, 0.95), "p99": pct(asc, 0.99), "max": asc[-1],
        "stutters": sum(1 for v in asc if v > 2 * med),
    }

def main(paths):
    if not paths:
        print(__doc__); return 1
    rows = [(os.path.basename(p), stats(load(p))) for p in paths]
    base = rows[0][1]
    print("| run | frames | avg FPS | 1% low | 0.1% low | p50 ms | p99 ms | max ms | stutters | avg vs base | 1% low vs base |")
    print("|---|--:|--:|--:|--:|--:|--:|--:|--:|--:|--:|")
    for name, s in rows:
        d_avg = (s["avg"] / base["avg"] - 1) * 100
        d_low = (s["low1"] / base["low1"] - 1) * 100
        print(f"| {name} | {s['frames']} | {s['avg']:.1f} | {s['low1']:.1f} | {s['low01']:.1f} | {s['p50']:.2f} | {s['p99']:.2f} | {s['max']:.2f} | {s['stutters']} | {d_avg:+.1f}% | {d_low:+.1f}% |")
    return 0

if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
