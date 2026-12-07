# `.a2x` — Agat-9, Apple II mixed graphics and text

The graphics page and the text page of the Agat-9 in the mixed Apple II mode. 9216 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 8192 | the graphics page shown (`2000` or `4000`), as is |
| 8192 | 1024 | the text page shown (`400` or `800`), as is |

## Graphics page

280 × 192 points in the order of the Apple II memory: line `y` starts at `(y & 7) × 1024 + ((y >> 3) & 7) × 128 + (y >> 6) × 40`, 40 bytes of 7 points, the low bit left, bit 7 choosing the colours of the byte as on the Apple II. They follow eCat.

## Text page

40 × 24 characters in the order of the Apple II memory: row `y` starts at `(y & 7) × 128 + (y >> 3) × 40`. The two high bits of a byte make the character inverse (`00`), blinking (`01`, drawn in its visible phase) or normal; the characters are 7 × 8 points, drawn with the font of the Agat-9.

## Picture

280 × 192: the first 160 lines of the graphics, the last 4 rows of the text under them.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
