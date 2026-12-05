"""Render the desk-room background plates from the Bullbear design source.

The room is drawn by tools/plates/DeskRoom.dc.html, the shared "room" part of the
design canvas. This script expands its template for each plate state, renders the
result in headless Chrome and writes PNG plates for the game.

Usage:
    python3 tools/render_plates.py FONT_DIR OUTPUT_DIR [--chrome PATH] [--only NAME]

FONT_DIR holds VT323-Regular.ttf, SpecialElite-Regular.ttf and IMFeENsc28P.ttf.
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "plates" / "DeskRoom.dc.html"
WIDTH, HEIGHT = 1280, 720
# Every lens renders at 1x: the dithered ones work in 1x cells, and the clean one's film grain
# makes a 2x plate several times larger for little gain once the game scales it smoothly.
SCALE = {"fine": 1, "chunky": 1, "off": 1}
FONTS = {
    "VT323": "VT323-Regular.ttf",
    "Special Elite": "SpecialElite-Regular.ttf",
    "IM Fell English SC": "IMFeENsc28P.ttf",
}
DEFAULT_CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

# Props shared by every plate: no animation, no on-screen back tag (the game draws it).
BASE = {"motion": False, "back": False, "glow": "none", "grain": 0.4}
LENSES = ("fine", "chunky", "off")

# name -> props for the default fine lens; other lenses add a suffix.
PLATES = {
    "desk-c0": {"camera": "desk", "charms": 0},
    "desk-c2": {"camera": "desk", "charms": 2},
    "desk-lit": {"camera": "desk", "charms": 2, "glow": "all"},
    "monitor-c0": {"camera": "monitor", "charms": 0},
    "monitor-c2": {"camera": "monitor", "charms": 2},
    "desk-cleared": {
        "camera": "desk",
        "charms": 2,
        "stamp": "cleared",
        "screenTitle": "STAGE n",
        "screenSub": "CLEARED_",
    },
    "desk-void": {
        "camera": "desk",
        "charms": 2,
        "stamp": "void",
        "torn": True,
        "idolsDown": True,
        "bulb": "out",
        "screenTitle": "",
        "screenSub": "NO CARRIER",
    },
    "desk-paid": {
        "camera": "desk",
        "charms": 2,
        "stamp": "paid",
        "bulb": "bright",
        "screenTitle": "PAID",
        "screenSub": "IN FULL_",
    },
}

# Overlay parts of the design: name -> (source, width, height). Rendered at 2x on transparency.
PARTS = {"crt-glass": ("CrtGlass.dc.html", 680, 500)}

HARNESS = """<!doctype html>
<html><head><meta charset="utf-8"><style>
{fonts}
html,body{{margin:0;background:{background};overflow:hidden}}
*{{animation:none!important;transition:none!important}}
</style></head><body><div id="root"></div>
<script>
const SOURCE = {source};
const PROPS = {props};
class DCLogic {{ constructor(props) {{ this.props = props; }} }}
const doc = new DOMParser().parseFromString(SOURCE, "text/html");
const script = doc.querySelector("script[data-dc-script]").textContent;
const Component = new Function("DCLogic", script + "\\nreturn Component;")(DCLogic);
const vals = new Component(PROPS).renderVals();
if (PROPS.glow === "all") {{
  const lit = "filter: brightness(1.35) drop-shadow(0 0 14px rgba(255,196,110,0.45))";
  for (const key of Object.keys(vals.looks)) vals.looks[key] = lit;
}}
const lookup = (path) => path.trim().split(".").reduce((value, key) => value[key], vals);
const resolve = (expr) => {{
  const name = expr.trim();
  return name === "true" ? true : name === "false" ? false : lookup(name);
}};
let markup = doc.querySelector("x-dc").innerHTML;
markup = markup.replace(/<helmet>[\\s\\S]*?<\\/helmet>/, "");
markup = markup.replace(/<sc-if value="\\{{\\{{([^}}]*)\\}}\\}}"[^>]*>([\\s\\S]*?)<\\/sc-if>/g,
  (_, expr, body) => resolve(expr) ? body : "");
markup = markup.replace(/\\{{\\{{([^}}]*)\\}}\\}}/g, (_, expr) => String(resolve(expr)));
document.getElementById("root").innerHTML = markup;
</script></body></html>
"""


def font_faces(font_dir: Path) -> str:
    rules = []
    for family, file_name in FONTS.items():
        path = font_dir / file_name
        if not path.is_file():
            raise SystemExit(f"Missing font: {path}")
        rules.append(f"@font-face{{font-family:'{family}';src:url('{path.as_uri()}');}}")
    return "\n".join(rules)


def render(
    chrome: str, html: Path, output: Path, scale: int, size: tuple[int, int] = (WIDTH, HEIGHT)
) -> None:
    subprocess.run(
        [
            chrome,
            "--headless=new",
            "--disable-gpu",
            "--hide-scrollbars",
            "--allow-file-access-from-files",
            "--default-background-color=00000000",
            f"--window-size={size[0]},{size[1]}",
            f"--force-device-scale-factor={scale}",
            "--virtual-time-budget=5000",
            f"--screenshot={output}",
            html.as_uri(),
        ],
        check=True,
        capture_output=True,
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("font_dir", type=Path)
    parser.add_argument("output_dir", type=Path)
    parser.add_argument("--chrome", default=DEFAULT_CHROME)
    parser.add_argument("--only", action="append", default=[])
    parser.add_argument("--lens", action="append", choices=LENSES, default=[])
    args = parser.parse_args()
    if shutil.which(args.chrome) is None and not Path(args.chrome).is_file():
        raise SystemExit(f"Chrome not found: {args.chrome}")

    source = SOURCE.read_text(encoding="utf-8")
    fonts = font_faces(args.font_dir.resolve())
    args.output_dir.mkdir(parents=True, exist_ok=True)
    lenses = args.lens or ["fine"]
    with tempfile.TemporaryDirectory() as scratch:
        for name, props in PLATES.items():
            if args.only and name not in args.only:
                continue
            for lens in lenses:
                plate = name if lens == "fine" else f"{name}-{lens}"
                html = Path(scratch) / f"{plate}.html"
                values = {**BASE, **props, "lens": lens}
                html.write_text(
                    HARNESS.format(
                        background="#0C0A07",
                        fonts=fonts,
                        source=json.dumps(source).replace("</", "<\\/"),
                        props=json.dumps(values),
                    ),
                    encoding="utf-8",
                )
                output = (args.output_dir / f"{plate}.png").resolve()
                render(args.chrome, html, output, SCALE[lens])
                print(f"{plate}: {output.stat().st_size} bytes")
        for name, (file_name, width, height) in PARTS.items():
            if args.only and name not in args.only:
                continue
            html = Path(scratch) / f"{name}.html"
            part = (ROOT / "plates" / file_name).read_text(encoding="utf-8")
            html.write_text(
                HARNESS.format(
                    background="transparent",
                    fonts=fonts,
                    source=json.dumps(part).replace("</", "<\\/"),
                    props=json.dumps({}),
                ),
                encoding="utf-8",
            )
            output = (args.output_dir / f"{name}.png").resolve()
            render(args.chrome, html, output, 2, (width, height))
            print(f"{name}: {output.stat().st_size} bytes")
    return 0


if __name__ == "__main__":
    sys.exit(main())
