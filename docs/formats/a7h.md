# `.a7h` — Agat-7, ГВР: 256 × 256, black and white

The page of the Agat-7 in its high resolution graphics. 8192 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the page shown, as is |

## Points

256 rows of 32 bytes, a point a bit, the high bit left: 1 white, 0 black.

## Picture

256 × 256 points.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
