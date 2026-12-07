# `.a9m` — Agat-9, ЦГСР: 128 × 128, 16 colours

The page of the Agat-9 in its colour middle resolution graphics. 8192 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the page shown, as is |

## Points

128 rows of 64 bytes, two points a byte, the high nibble left; each nibble an index into the 16 colours.

## Colours

The 16 colours of the standard palette of the Agat ([agatcomp.ru](https://agatcomp.ru/agat/Hardware/useful/ColorSet.shtml)): the bits of an index are `IBGR`; a component that is on is 217, or 255 with I, and one that is off is 0, or 38 with I. They follow [eCat](https://github.com/Ptr314/ecat3).

## Picture

128 × 128 points.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
