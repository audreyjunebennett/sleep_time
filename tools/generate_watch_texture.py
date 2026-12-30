#!/usr/bin/env python3
"""Generate Daily Watch's 16x16 atlas at player-skin pixel density.

Each swatch is a flat color with at most one intentional shade band.
No per-pixel noise. Resource packs can replace the PNG directly.
"""

from __future__ import annotations

import struct
import zlib
from pathlib import Path

W = H = 16
pixels = [(0, 0, 0, 0)] * (W * H)

# Warm gold, ivory, and leather. A handful of colors, matching skin palettes.
GOLD = (214, 164, 68, 255)
GOLD_HI = (236, 204, 112, 255)
GOLD_LO = (158, 110, 38, 255)
LEATHER = (78, 46, 28, 255)
LEATHER_LO = (54, 32, 20, 255)
IVORY = (244, 236, 214, 255)
HAND = (52, 36, 26, 255)
HAND_MIN = (74, 50, 34, 255)
MARKER = (92, 62, 32, 255)


def put(x: int, y: int, rgba: tuple[int, int, int, int]) -> None:
    if 0 <= x < W and 0 <= y < H:
        pixels[y * W + x] = rgba


def fill(x0: int, y0: int, x1: int, y1: int, rgba: tuple[int, int, int, int]) -> None:
    for y in range(y0, y1):
        for x in range(x0, x1):
            put(x, y, rgba)


def swatch(x0: int, y0: int, base: tuple[int, int, int, int], hi: tuple[int, int, int, int], lo: tuple[int, int, int, int]) -> None:
    """4x4 metal cluster: highlight on the top edge, shadow on the bottom edge."""
    fill(x0, y0, x0 + 4, y0 + 4, base)
    for x in range(x0, x0 + 4):
        put(x, y0, hi)
        put(x, y0 + 3, lo)


# Gold case, highlight, shadow, crown.
swatch(0, 0, GOLD, GOLD_HI, GOLD_LO)
swatch(4, 0, GOLD_HI, (246, 220, 140, 255), GOLD)
swatch(8, 0, GOLD_LO, GOLD, (120, 80, 28, 255))
swatch(12, 0, GOLD, GOLD_HI, GOLD_LO)

# Leather strap, darker inner leather, buckle, hands.
fill(0, 4, 4, 8, LEATHER)
for x in range(4):
    put(x, 7, LEATHER_LO)
fill(4, 4, 8, 8, LEATHER_LO)
swatch(8, 4, GOLD, GOLD_HI, GOLD_LO)
fill(12, 4, 16, 8, HAND)
put(12, 4, (78, 54, 36, 255))

# Ivory dial, marker ink, pivot.
fill(0, 8, 8, 16, IVORY)
fill(8, 8, 12, 12, MARKER)
swatch(12, 8, GOLD, GOLD_HI, GOLD_LO)

# Spare ivory, and a slightly lighter minute-hand swatch.
fill(8, 12, 12, 16, IVORY)
fill(12, 12, 16, 16, HAND_MIN)
put(12, 12, (96, 68, 44, 255))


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
