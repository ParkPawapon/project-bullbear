"""Bake the Bullbear bitmap fonts from the design's three TTF files.

Each family is baked at a few sizes, at twice the logical size so text stays sharp
on 2x displays. The output is a BMFont text descriptor plus one PNG page per font,
which libGDX loads with BitmapFont.

Usage:
    python3 tools/bake_fonts.py FONT_DIR OUTPUT_DIR

Requires Pillow. FONT_DIR holds VT323-Regular.ttf, SpecialElite-Regular.ttf and
IMFeENsc28P.ttf (see THIRD_PARTY_NOTICES.md for their sources and checksums).
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

DENSITY = 2
PAGE_WIDTH = 1024
PADDING = 2
CHARACTERS = (
    "".join(chr(code) for code in range(32, 127))
    + " ·×÷—’→−▲▼●◀▶"
)

# name -> (file, logical sizes)
FAMILIES = {
    "vt323": ("VT323-Regular.ttf", (16, 20, 24, 32, 72)),
    "special-elite": ("SpecialElite-Regular.ttf", (12, 16, 20)),
    "fell": ("IMFeENsc28P.ttf", (16, 32, 76)),
}


def has_glyph(font: ImageFont.FreeTypeFont, character: str, missing: Image.Image) -> bool:
    if character in (" ", " "):
        return True
    mask = font.getmask(character)
    image = Image.frombytes("L", mask.size, bytes(mask)) if mask.size[0] else None
    if image is None:
        return False
    return image.size != missing.size or ImageChops.difference(image, missing).getbbox() is not None


def shape(character: str, font: ImageFont.FreeTypeFont) -> tuple[Image.Image, int, int, int]:
    """Draw a symbol the font lacks, sized to the font's capital height."""
    left, top, right, bottom = font.getbbox("H", anchor="ls")
    cap = bottom - top
    size = max(round(cap * 0.8), 4)
    image = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(image)
    end = size - 1
    if character == "\u25b2":
        draw.polygon([(0, end), (end / 2, 0), (end, end)], fill=255)
    elif character == "\u25bc":
        draw.polygon([(0, 0), (end, 0), (end / 2, end)], fill=255)
    elif character == "\u25c0":
        draw.polygon([(end, 0), (end, end), (0, end / 2)], fill=255)
    elif character == "\u25b6":
        draw.polygon([(0, 0), (end, end / 2), (0, end)], fill=255)
    elif character == "\u25cf":
        draw.ellipse([0, 0, end, end], fill=255)
    elif character == "\u2192":
        stroke = max(size // 7, 1)
        middle = end / 2
        draw.rectangle([0, middle - stroke, end - size // 3, middle + stroke], fill=255)
        draw.polygon([(end - size // 2, 0), (end, middle), (end - size // 2, end)], fill=255)
    elif character == "\u2212":
        stroke = max(size // 8, 1)
        draw.rectangle([0, end / 2 - stroke, end, end / 2 + stroke], fill=255)
    else:
        raise ValueError(character)
    yoffset = -cap + (cap - size) // 2
    return image, left, yoffset, size + max(size // 3, 2)


SHAPES = "\u2192\u2212\u25b2\u25bc\u25cf\u25c0\u25b6"


def bake(font_path: Path, name: str, logical: int, output: Path) -> list[str]:
    pixels = logical * DENSITY
    font = ImageFont.truetype(str(font_path), pixels)
    ascent, descent = font.getmetrics()
    notdef = font.getmask("￿")
    missing = Image.frombytes("L", notdef.size, bytes(notdef))

    glyphs = []
    skipped = []
    for character in CHARACTERS:
        if not has_glyph(font, character, missing):
            if character in SHAPES:
                image, left, top, advance = shape(character, font)
                glyphs.append((character, image, left, top, advance))
            else:
                skipped.append(character)
            continue
        left, top, right, bottom = font.getbbox(character, anchor="ls")
        width, height = max(right - left, 0), max(bottom - top, 0)
        image = Image.new("L", (width, height), 0)
        if width and height:
            ImageDraw.Draw(image).text((-left, -top), character, font=font, fill=255, anchor="ls")
        glyphs.append((character, image, left, top, round(font.getlength(character))))

    x = y = PADDING
    row = 0
    placed = []
    for character, image, left, top, advance in glyphs:
        if x + image.width + PADDING > PAGE_WIDTH:
            x, y, row = PADDING, y + row + PADDING, 0
        placed.append((character, image, x, y, left, top, advance))
        x += image.width + PADDING
        row = max(row, image.height)
    height = 1
    while height < y + row + PADDING:
        height *= 2

    page = Image.new("LA", (PAGE_WIDTH, height), (255, 0))
    for _, image, gx, gy, *_ in placed:
        glyph = Image.merge("LA", (Image.new("L", image.size, 255), image))
        page.paste(glyph, (gx, gy))
    stem = f"{name}-{logical}"
    page.convert("RGBA").save(output / f"{stem}.png", optimize=True)

    lines = [
        f'info face="{name}" size={pixels} bold=0 italic=0 charset="" unicode=1 '
        f"stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing={PADDING},{PADDING}",
        f"common lineHeight={ascent + descent} base={ascent} scaleW={PAGE_WIDTH} "
        f"scaleH={height} pages=1 packed=0",
        f'page id=0 file="{stem}.png"',
        f"chars count={len(placed)}",
    ]
    for character, image, gx, gy, left, top, advance in placed:
        lines.append(
            f"char id={ord(character)} x={gx} y={gy} width={image.width} "
            f"height={image.height} xoffset={left} yoffset={ascent + top} "
            f"xadvance={advance} page=0 chnl=15"
        )
    (output / f"{stem}.fnt").write_text("\n".join(lines) + "\n", encoding="utf-8")
    return skipped


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("font_dir", type=Path)
    parser.add_argument("output_dir", type=Path)
    args = parser.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=True)
    for name, (file_name, sizes) in FAMILIES.items():
        path = args.font_dir / file_name
        if not path.is_file():
            raise SystemExit(f"Missing font: {path}")
        for size in sizes:
            skipped = bake(path, name, size, args.output_dir)
            note = f" (no glyph: {' '.join(f'U+{ord(c):04X}' for c in skipped)})" if skipped else ""
            print(f"{name}-{size}{note}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
