# `.a2h` — Agat-9, Apple II graphics

The graphics page of the Agat-9 in the Apple II mode. 8192 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the graphics page shown (`2000` or `4000`), as is |

## Graphics page

280 × 192 points in the order of the Apple II memory: line `y` starts at `(y & 7) × 1024 + ((y >> 3) & 7) × 128 + (y >> 6) × 40`, 40 bytes of 7 points, the low bit left, bit 7 choosing the colours of the byte as on the Apple II. They follow eCat.

## Picture

280 × 192 points. The picture of 192 lines stands amid the 256 lines of the Agat, black above and below: 280 × 256.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
