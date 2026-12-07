# `.v6h` — Vector-06C, 512 points in a line, 4 colours

The screen of the Vector-06C in its mode of 512 points in a line, and the registers its picture needs. 32 786 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 32 768 | screen memory `8000–FFFF`, as is |
| 32 768 | 16 | the palette: colour 0 to 15, one byte each, as written to port `0C` |
| 32 784 | 1 | the scroll: the value of port `03` |
| 32 785 | 1 | the border colour: an index 0–15 into the palette |

## Screen memory

Four planes of 8 KB: `8000`, `A000`, `C000`, `E000` (offsets 0, 8192, 16 384, 24 576 of the file). Each plane is 32 columns of 256 bytes: byte `column × 256 + row` of a plane holds 8 bits of row `row` in column `column`, the high bit leftmost.

The scroll moves the rows: line `y` of the screen, counted from the top, 0 to 255, shows row `(scroll − y) & 0xFF`. With the scroll of a reset, `FF`, the top line is row 255.

## Points

Every bit of a column is a point. Taking the four bits of a place in the planes as the index `8000` bit 3, `A000` bit 2, `C000` bit 1, `E000` bit 0, the left point of the place has the colour `index & 0x03` (planes `C000`, `E000`), the right one `index & 0x0C` (planes `8000`, `A000`). The border colour is split the same way, its points taking `border & 0x0C` and `border & 0x03` in turns from the left edge of the picture, as Emu80 draws them.

## Palette byte

`BBGGGRRR`: red in bits 0–2, green in bits 3–5, blue in bits 6–7. It is turned into RGB as [Emu80](https://github.com/vpyk/emu80v4) does, by repeating the bits: red and green `v << 5 | v << 2 | v >> 1` of their 3 bits, blue `v × 0x55` of its 2 bits.

## Picture

512 × 256 points, with a border of 56 points on the left and on the right and 16 lines above and below: 624 × 288.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the palette, the scroll, the border or the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of Emu80 from the memory of its renderer (`wasmEmuGetNativeScreen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
