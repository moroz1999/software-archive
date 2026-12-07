# `.bkm` — BK-0010 and BK-0011M, black-and-white monitor

The screen of a BK looked at on a black-and-white monitor, and the register its picture needs. 16 386 bytes, no header; told by the extension and the size. A program drawn for this monitor looks wrong on a colour one, so the monitor is part of the format.

| Offset | Size | Content |
|---|---|---|
| 0 | 16 384 | the screen page shown, as is |
| 16 384 | 2 | the scroll register `177664`, low byte first |

## Screen page

`040000–077777` on the BK-0010; on the BK-0011M one of its two screen pages, the one bit 15 of register `177662` chose. 256 rows of 64 bytes; a row is 32 words, each word low byte first, and in a byte the low bits are on the left.

## Scroll register

- Its low byte moves the rows: line `y` of the screen, counted from the top, 0 to 255, shows row `(scroll + 40 + y) & 0xFF`; `330` octal, the value of a reset, puts row 0 at the top.
- Bit 9 clear shows only the top 64 lines, a quarter of the screen; the rest is black.

## Points

512 points in a line, a bit each: 1 white, 0 black.

## Picture

512 × 256 points.

## What it does not hold

The registers are those of the moment the screenshot was taken: a program that changes the scroll or the screen page within a frame was seen otherwise than its screenshot is drawn.

Written by `frame.html` of the BK from the state of the emulator ([features/release-play.md](../features/release-play.md#native-screenshots)).
