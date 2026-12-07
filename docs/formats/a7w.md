# `.a7w` — Agat-7, АЦР-64: text of 64 columns

The text page of the Agat-7 in its mode of 64 columns, and whether it is inverted. 2049 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 2048 | the page shown, as is |
| 2048 | 1 | 1 when the text is inverted (bit 2 of the mode port clear), else 0 |

## Text

32 rows of 64 characters, a byte each, in one colour. A row of text is 8 lines high; the characters are 7 × 8 points, drawn with the font of the model from its ROM.

## Picture

64 × 32 characters of 7 × 8 points, 448 × 256, between black sides of 32 points: 512 × 256, as the Agat shows them.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
