#!/usr/bin/env python3
"""Generate Daily Watch's 64x64 pixel-art atlas. No third-party image libraries."""

from __future__ import annotations

import struct
import zlib
from pathlib import Path

W = H = 64
pixels = [(0, 0, 0, 0)] * (W * H)


def put(x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
    if 0 <= x < W and 0 <= y < H:
        pixels[y * W + x] = rgba


def fill(x0: int, y0: int, x1: int, y1: int, rgba: tuple[int, int, int, int]) -> None:
    for y in range(y0, y1):
        for x in range(x0, x1):
            put(x, y, rgba)


def shade(base: tuple[int, int, int], delta: int) -> tuple[int, int, int, int]:
    r, g, b = base
    return (
        max(0, min(255, r + delta)),
        max(0, min(255, g + delta)),
        max(0, min(255, b + delta)),
        255,
    )


# --- Gold: warm Minecraft-like metal with bevel noise ---
GOLD = (212, 164, 58)
GOLD_HI = (242, 214, 112)
GOLD_MID = (196, 142, 42)
GOLD_LO = (138, 92, 28)
GOLD_DK = (92, 60, 18)

fill(0, 0, 16, 16, (*GOLD, 255))
for y in range(16):
    for x in range(16):
        n = ((x * 13 + y * 7) ^ (x * y)) & 7
        if x == 0 or y == 0:
            put(x, y, (*GOLD_HI, 255))
        elif x == 15 or y == 15:
            put(x, y, (*GOLD_LO, 255))
        elif n == 0:
            put(x, y, shade(GOLD, 18))
        elif n == 1:
            put(x, y, shade(GOLD, -16))
        else:
            put(x, y, (*GOLD, 255))

fill(16, 0, 32, 16, (*GOLD_HI, 255))
for y in range(16):
    for x in range(16, 32):
        if (x + y) % 5 == 0:
            put(x, y, (*GOLD, 255))
        if y == 0:
            put(x, y, (255, 236, 170, 255))

fill(32, 0, 48, 16, (*GOLD_LO, 255))
for y in range(16):
    for x in range(32, 48):
        if x == 32 or y == 15:
            put(x, y, (*GOLD_DK, 255))
        elif (x * 3 + y) % 6 == 0:
            put(x, y, (*GOLD_MID, 255))

# Crown metal, slightly redder gold
fill(48, 0, 64, 16, (*GOLD_MID, 255))
for y in range(16):
    for x in range(48, 64):
        ridge = (x - 48) % 3
        if ridge == 0:
            put(x, y, (*GOLD_HI, 255))
        elif ridge == 2:
            put(x, y, (*GOLD_LO, 255))
        if y in (0, 15):
            put(x, y, (*GOLD_DK, 255))

# --- Leather strap ---
LEATHER = (92, 54, 32)
LEATHER_HI = (122, 76, 46)
LEATHER_LO = (62, 34, 20)
STITCH = (214, 186, 132)

fill(0, 16, 16, 32, (*LEATHER, 255))
for y in range(16, 32):
    for x in range(16):
        grain = ((x * 5 + y * 11) ^ (y * 3)) & 7
        if grain < 2:
            put(x, y, (*LEATHER_HI, 255))
        elif grain > 5:
            put(x, y, (*LEATHER_LO, 255))
        # edge wear
        if x in (0, 15) or y in (16, 31):
            put(x, y, (*LEATHER_LO, 255))

fill(16, 16, 32, 32, (*LEATHER, 255))
for y in range(16, 32):
    for x in range(16, 32):
        grain = ((x * 9 + y * 4) ^ x) & 7
        put(x, y, (*LEATHER_HI, 255) if grain < 2 else (*LEATHER, 255) if grain < 6 else (*LEATHER_LO, 255))
        # stitch rows
        if y in (18, 29) and (x % 2 == 0):
            put(x, y, (*STITCH, 255))
        if x in (18, 29) and (y % 2 == 0):
            put(x, y, (*STITCH, 255))

# Buckle / keeper plate
fill(32, 16, 48, 32, (*GOLD_MID, 255))
for y in range(16, 32):
    for x in range(32, 48):
        if x in (32, 47) or y in (16, 31):
            put(x, y, (*GOLD_DK, 255))
        elif 36 <= x <= 43 and 20 <= y <= 27:
            put(x, y, (*LEATHER_LO, 255))  # hole
        elif x in (34, 45) or y in (18, 29):
            put(x, y, (*GOLD_HI, 255))

# Strap holes
fill(48, 16, 64, 32, (*LEATHER_LO, 255))
for i, hx in enumerate((51, 55, 59)):
    for y in range(22, 26):
        put(hx, y, (28, 16, 10, 255))
        put(hx + 1, y, (28, 16, 10, 255))

# --- Watch face ---
FACE = (236, 226, 198)
FACE_RING = (210, 196, 160)
INK = (42, 32, 24)
fill(0, 32, 32, 64, (*FACE, 255))
cx, cy, r = 16, 48, 15
for y in range(32, 64):
    for x in range(32):
        dx, dy = x - cx + 0.5, y - cy + 0.5
        d = (dx * dx + dy * dy) ** 0.5
        if d > 15.2:
            put(x, y, (0, 0, 0, 0))
        elif d > 13.4:
            put(x, y, (*FACE_RING, 255))
        elif d > 12.6:
            put(x, y, (188, 170, 132, 255))
        else:
            # faint paper grain
            if ((x * 3 + y * 5) & 7) == 0:
                put(x, y, (228, 216, 186, 255))

# Hour markers: 12 ticks, longer at 12/3/6/9
import math

for i in range(12):
    ang = math.radians(i * 30 - 90)
    outer = 12.2
    inner = 9.4 if i % 3 == 0 else 10.6
    steps = 8 if i % 3 == 0 else 5
    for s in range(steps):
        t = inner + (outer - inner) * (s / max(1, steps - 1))
        x = int(round(cx + math.cos(ang) * t - 0.5))
        y = int(round(cy + math.sin(ang) * t - 0.5))
        put(x, y, (*INK, 255))
        if i % 3 == 0:
            put(x + (1 if abs(math.cos(ang)) < 0.4 else 0), y + (1 if abs(math.sin(ang)) < 0.4 else 0), (*INK, 255))

# Tiny 12 pip
put(16, 36, (*GOLD_MID, 255))
put(15, 36, (*GOLD, 255))

# Hands live as geometry; this strip is the dark hand metal
fill(32, 32, 40, 64, (36, 28, 22, 255))
for y in range(32, 64):
    put(32, y, (70, 54, 40, 255))
    put(39, y, (22, 16, 12, 255))
    if y % 4 == 0:
        put(35, y, (90, 70, 48, 255))

# Minute-hand highlight strip
fill(40, 32, 48, 64, (48, 36, 28, 255))
for y in range(32, 64):
    put(43, y, (120, 96, 64, 255))

# Pivot / cap
fill(48, 32, 56, 40, (*GOLD, 255))
fill(50, 34, 54, 38, (*GOLD_HI, 255))
put(51, 35, (*GOLD_LO, 255))

# Spare cream
fill(56, 32, 64, 40, (*FACE, 255))

# Lug gold
fill(48, 40, 64, 48, (*GOLD_MID, 255))
for y in range(40, 48):
    put(48, y, (*GOLD_HI, 255))
    put(63, y, (*GOLD_LO, 255))

# Dark outline color
fill(48, 48, 64, 64, (24, 18, 14, 255))


def write_png(path: Path) -> None:
    raw = b"".join(
        b"\x00" + b"".join(struct.pack("BBBB", *pixels[y * W + x]) for x in range(W))
        for y in range(H)
    )

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    )


out = Path(__file__).resolve().parents[1] / "src/client/resources/assets/dailywatch/textures/watch.png"
write_png(out)
print(f"wrote {out}")
