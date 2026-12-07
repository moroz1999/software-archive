# `.a9t` — Agat-9, АЦР-32: text of 32 columns in colour

The text page of the Agat-9 in its mode of 32 columns. 2048 bytes, no header; told by the extension and the size.

| Offset | Size | Content |
|---|---|---|
| 0 | 2048 | the page shown, as is |

## Text

32 rows of 32 positions, each position two bytes: the character, then the attribute. A row of text is 8 lines high. The colour of the attribute is its bits 0–2 with bit 4 as bit 3, an index into the 16 colours; bit 5 shows the character as it is, bit 3 makes it blink (drawn in its visible phase), otherwise it is drawn inverted. The characters are 7 × 8 points, drawn with the font of the model from its ROM.

## Picture

32 × 32 characters of 7 × 8 points, 224 × 256, between black sides of 16 points: 256 × 256, as the Agat shows them.

## Colours

The 16 colours of the standard palette of the Agat ([agatcomp.ru](https://agatcomp.ru/agat/Hardware/useful/ColorSet.shtml)): the bits of an index are `IBGR`; a component that is on is 217, or 255 with I, and one that is off is 0, or 38 with I. They follow [eCat](https://github.com/Ptr314/ecat3).

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the mode within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of eCat from the display of the emulator (`wasm_native_screen` of our fork) ([features/release-play.md](../features/release-play.md#native-screenshots)).
