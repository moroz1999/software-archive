# `.a2t` — Agat-9, Apple II text

The text page of the Agat-9 in the Apple II mode, and its palette. 1025 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 1024 | the text page shown (`400` or `800`), as is |
| 1024 | 1 | the palette, 0–3: the two palette switches of the Agat-9 (`C058–C05B`) |

## Text page

40 × 24 characters in the order of the Apple II memory: row `y` starts at `(y & 7) × 128 + (y >> 3) × 40`. The two high bits of a byte make the character inverse (`00`), blinking (`01`, drawn in its visible phase) or normal; the characters are 7 × 8 points, drawn with the font of the Agat-9 in the two colours of the palette:

| Palette | colours 0, 1 |
|---|---|
| 0 | 0, 15 |
| 1 | 15, 0 |
| 2 | 0, 2 |
| 3 | 2, 0 |

## Picture

40 × 24 characters of 7 × 8 points: 280 × 192. The picture of 192 lines stands amid the 256 lines of the Agat, black above and below: 280 × 256.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
