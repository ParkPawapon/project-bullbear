# Runtime assets

| Path | Origin |
|---|---|
| `fonts/` | BMFont descriptors and pages baked by `tools/bake_fonts.py` from VT323, Special Elite and IM Fell English SC at twice their logical size. |
| `plates/` | Room backgrounds rendered by `tools/render_plates.py` from `tools/plates/DeskRoom.dc.html`, the room part of the project's design canvas, once per lens (`-chunky` and `-off` suffixes; none for the default fine lens), and the CRT glass from `tools/plates/CrtGlass.dc.html`. |

The skin also creates a one-pixel white texture at startup for fills. Sources, licenses and checksums are in the [third-party notices](../../../../../THIRD_PARTY_NOTICES.md). Load assets from the classpath with lowercase paths under this directory.
