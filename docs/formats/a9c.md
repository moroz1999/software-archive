# `.a9c` — Agat-9, ЦГВР: 256 × 256, 4 colours

The two banks of the Agat-9 in its colour high resolution graphics, and its palette. 16 385 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the even rows: the first bank |
| 8192 | 8192 | the odd rows: the second bank |
| 16 384 | 1 | the palette, 0–3: the two palette switches of the Agat-9 (`C058–C05B`) |

## Points

Row `y` is at `(y & 1) × 8192 + (y >> 1) × 64`: 64 bytes, four points a byte of two bits each, the high bits left. The palette turns the two bits into one of the 16 colours:

| Palette | colours 0, 1, 2, 3 |
|---|---|
| 0 | 0, 1, 2, 4 |
| 1 | 15, 1, 2, 4 |
| 2 | 0, 0, 2, 4 |
| 3 | 0, 1, 0, 4 |

## Colours

The 16 colours of the standard palette of the Agat ([agatcomp.ru](https://agatcomp.ru/agat/Hardware/useful/ColorSet.shtml)): the bits of an index are `IBGR`; a component that is on is 217, or 255 with I, and one that is off is 0, or 38 with I. They follow [eCat](https://github.com/Ptr314/ecat3).

## Picture

256 × 256 points.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode or the palette within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
