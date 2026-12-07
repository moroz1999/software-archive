# `.a9h` — Agat-9, МГВР: 256 × 256, 2 colours

The page of the Agat-9 in its mono high resolution graphics, and its palette. 8193 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the page shown, as is |
| 8192 | 1 | the palette, 0–3: the two palette switches of the Agat-9 (`C058–C05B`) |

## Points

256 rows of 32 bytes, a point a bit, the high bit left. The palette turns the bit into one of the 16 colours:

| Palette | colours 0, 1 |
|---|---|
| 0 | 0, 15 |
| 1 | 15, 0 |
| 2 | 0, 2 |
| 3 | 2, 0 |

## Colours

The 16 colours of the standard palette of the Agat ([agatcomp.ru](https://agatcomp.ru/agat/Hardware/useful/ColorSet.shtml)): the bits of an index are `IBGR`; a component that is on is 217, or 255 with I, and one that is off is 0, or 38 with I. They follow [eCat](https://github.com/Ptr314/ecat3).

## Picture

256 × 256 points.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode or the palette within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
