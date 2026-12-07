package com.archive.backend.software.infra.screen;

import com.archive.backend.software.domain.ScreenshotFormat;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Draws a native screenshot in the resolution of its mode, as its emulator shows it (docs/formats): the Vector as Emu80,
 * the BK as the bk-catalog emulator, the Agat as eCat. Every format is drawn by the rules of its specification.
 */
public final class NativeScreens {

    private static final int BLACK = 0x000000;
    private static final int WHITE = 0xFFFFFF;

    private NativeScreens() {}

    public static Raster render(ScreenshotFormat format, byte[] dump) {
        return switch (format) {
            case VECTOR_256 -> vector(dump, false);
            case VECTOR_512 -> vector(dump, true);
            case BK_MONO -> bkMono(dump);
            case BK0010_COLOUR -> bkColour(dump, 0);
            case BK0011_COLOUR -> bkColour(dump, dump[BK_SCREEN + 2] & 0x0F);
            case AGAT7_LOW -> agatNibbles(dump, 64, 32);
            case AGAT7_MIDDLE, AGAT9_MIDDLE -> agatNibbles(dump, 128, 64);
            case AGAT7_HIGH -> agatBits(dump, 256, row -> row * 32, MONO_SHOWN);
            case AGAT7_TEXT32 -> agatText32(dump, Font.AGAT7);
            case AGAT7_TEXT64 -> agatText64(dump, Font.AGAT7, dump[2048] == 0 ? MONO_SHOWN : MONO_INVERTED);
            case AGAT9_COLOUR -> agat9Colour(dump);
            case AGAT9_MONO -> agatBits(dump, 256, row -> row * 32, AGAT9_TWO[dump[8192] & 3]);
            case AGAT9_DOUBLE -> agatBits(dump, 512, NativeScreens::bankRow, AGAT9_TWO[dump[16384] & 3]);
            case AGAT9_TEXT32 -> agatText32(dump, Font.AGAT9);
            case AGAT9_TEXT64 -> agatText64(dump, Font.AGAT9, AGAT9_TWO[dump[2048] & 3]);
            case APPLE_TEXT -> apple(dump, NONE, 0, AGAT9_TWO[dump[1024] & 3], 0);
            case APPLE_GRAPHICS -> apple(dump, 0, NONE, AGAT9_TWO[0], APPLE_LINES);
            case APPLE_MIXED -> apple(dump, 0, 8192, AGAT9_TWO[dump[9216] & 3], APPLE_LINES - 32);
            case PNG, JPEG, GIF, WEBP, BMP -> throw new IllegalArgumentException("A picture is no native screenshot");
        };
    }

    // The Vector-06C (docs/formats/v6c.md, v6h.md)

    private static final int VECTOR_SCREEN = 32768;
    private static final int VECTOR_BORDER_LINES = 16;

    private static Raster vector(byte[] dump, boolean mode512) {
        int[] palette = new int[16];
        for (int i = 0; i < 16; i++) {
            palette[i] = vectorColour(dump[VECTOR_SCREEN + i] & 0xFF);
        }
        int scroll = dump[VECTOR_SCREEN + 16] & 0xFF;
        int border = dump[VECTOR_SCREEN + 17] & 0x0F;
        int points = mode512 ? 512 : 256;
        int side = mode512 ? 56 : 28;
        Raster raster = new Raster(points + 2 * side, 256 + 2 * VECTOR_BORDER_LINES);
        for (int y = 0; y < raster.height(); y++) {
            for (int x = 0; x < raster.width(); x++) {
                // In the 512 mode a border point takes one half of the border colour, the next one the other.
                raster.set(x, y, palette[mode512 ? (x % 2 == 0 ? border & 0x0C : border & 0x03) : border]);
            }
        }
        for (int line = 0; line < 256; line++) {
            int row = (scroll - line) & 0xFF;
            for (int point = 0; point < 256; point++) {
                int offset = (point >> 3) * 256 + row;
                int bit = 7 - (point & 7);
                int index = ((dump[offset] >> bit) & 1) << 3
                        | ((dump[0x2000 + offset] >> bit) & 1) << 2
                        | ((dump[0x4000 + offset] >> bit) & 1) << 1
                        | ((dump[0x6000 + offset] >> bit) & 1);
                int y = VECTOR_BORDER_LINES + line;
                if (mode512) {
                    raster.set(side + point * 2, y, palette[index & 0x03]);
                    raster.set(side + point * 2 + 1, y, palette[index & 0x0C]);
                } else {
                    raster.set(side + point, y, palette[index]);
                }
            }
        }
        return raster;
    }

    /** The palette byte {@code BBGGGRRR} as Emu80 turns it into RGB, repeating the bits. */
    private static int vectorColour(int value) {
        int red = value & 7;
        int green = (value >> 3) & 7;
        int blue = (value >> 6) & 3;
        return three(red) << 16 | three(green) << 8 | blue * 0x55;
    }

    private static int three(int value) {
        return value << 5 | value << 2 | value >> 1;
    }

    // The BK-0010 and BK-0011M (docs/formats/bkm.md, bkc.md, bk11.md)

    private static final int BK_SCREEN = 16384;
    private static final int BK_QUARTER = 64;

    private static final int BK_BLACK = BLACK;
    private static final int BK_BLUE = 0x0000FF;
    private static final int BK_GREEN = 0x00FF00;
    private static final int BK_RED = 0xFF0000;
    private static final int BK_YELLOW = 0xFFFF00;
    private static final int BK_MAGENTA = 0xFF00FF;
    private static final int BK_CYAN = 0x00FFFF;
    private static final int BK_WHITE = WHITE;
    private static final int BK_DARK_RED = 0x8B0000;
    private static final int BK_RED_BROWN = 0x804000;
    private static final int BK_SALAD = 0x55AB55;
    private static final int BK_LIGHT_GREEN = 0x80FF80;
    private static final int BK_VIOLET = 0xEE82EE;
    private static final int BK_VIOLET_BLUE = 0x8A2BE2;

    /** The 16 palettes of four colours of the bk-catalog emulator. */
    private static final int[][] BK_PALETTES = {
        {BK_BLACK, BK_BLUE, BK_GREEN, BK_RED},
        {BK_BLACK, BK_YELLOW, BK_MAGENTA, BK_RED},
        {BK_BLACK, BK_CYAN, BK_BLUE, BK_MAGENTA},
        {BK_BLACK, BK_GREEN, BK_CYAN, BK_YELLOW},
        {BK_BLACK, BK_MAGENTA, BK_CYAN, BK_WHITE},
        {BK_BLACK, BK_WHITE, BK_WHITE, BK_WHITE},
        {BK_BLACK, BK_DARK_RED, BK_RED_BROWN, BK_RED},
        {BK_BLACK, BK_SALAD, BK_LIGHT_GREEN, BK_YELLOW},
        {BK_BLACK, BK_VIOLET, BK_VIOLET_BLUE, BK_MAGENTA},
        {BK_BLACK, BK_LIGHT_GREEN, BK_VIOLET_BLUE, BK_RED_BROWN},
        {BK_BLACK, BK_SALAD, BK_VIOLET, BK_DARK_RED},
        {BK_BLACK, BK_CYAN, BK_YELLOW, BK_RED},
        {BK_BLACK, BK_RED, BK_GREEN, BK_CYAN},
        {BK_BLACK, BK_CYAN, BK_YELLOW, BK_WHITE},
        {BK_BLACK, BK_YELLOW, BK_GREEN, BK_WHITE},
        {BK_BLACK, BK_CYAN, BK_GREEN, BK_WHITE},
    };

    /** The row of the screen page line y shows, or -1 for a line the quarter screen leaves black. */
    private static int bkRow(byte[] dump, int line) {
        int scroll = (dump[BK_SCREEN] & 0xFF) | (dump[BK_SCREEN + 1] & 0xFF) << 8;
        boolean whole = (scroll & 0x200) != 0;
        return !whole && line >= BK_QUARTER ? -1 : (scroll + 40 + line) & 0xFF;
    }

    private static Raster bkMono(byte[] dump) {
        Raster raster = new Raster(512, 256);
        for (int y = 0; y < 256; y++) {
            int row = bkRow(dump, y);
            if (row >= 0) {
                for (int x = 0; x < 512; x++) {
                    int value = dump[row * 64 + (x >> 3)];
                    raster.set(x, y, ((value >> (x & 7)) & 1) == 0 ? BLACK : WHITE);
                }
            }
        }
        return raster;
    }

    private static Raster bkColour(byte[] dump, int palette) {
        Raster raster = new Raster(256, 256);
        for (int y = 0; y < 256; y++) {
            int row = bkRow(dump, y);
            if (row >= 0) {
                for (int x = 0; x < 256; x++) {
                    int value = dump[row * 64 + (x >> 2)];
                    raster.set(x, y, BK_PALETTES[palette][(value >> ((x & 3) * 2)) & 3]);
                }
            }
        }
        return raster;
    }

    // The Agat-7 and Agat-9 (docs/formats/a7*.md, a9*.md, a2*.md)

    /** The 16 colours of the standard palette of the Agat, by their index bits IBGR. */
    private static final int[] AGAT_COLOURS = new int[16];

    static {
        for (int i = 0; i < 16; i++) {
            int on = (i & 8) == 0 ? 217 : 255;
            int off = (i & 8) == 0 ? 0 : 38;
            AGAT_COLOURS[i] =
                    ((i & 1) != 0 ? on : off) << 16 | ((i & 2) != 0 ? on : off) << 8 | ((i & 4) != 0 ? on : off);
        }
    }

    private static final int[] MONO_SHOWN = {AGAT_COLOURS[0], AGAT_COLOURS[15]};
    private static final int[] MONO_INVERTED = {AGAT_COLOURS[15], AGAT_COLOURS[0]};

    /** The two colours of the palettes of the Agat-9 a point of a bit takes. */
    private static final int[][] AGAT9_TWO = {
        {AGAT_COLOURS[0], AGAT_COLOURS[15]},
        {AGAT_COLOURS[15], AGAT_COLOURS[0]},
        {AGAT_COLOURS[0], AGAT_COLOURS[2]},
        {AGAT_COLOURS[2], AGAT_COLOURS[0]},
    };

    /** The four colours of the palettes of the Agat-9 a point of two bits takes. */
    private static final int[][] AGAT9_FOUR = {{0, 1, 2, 4}, {15, 1, 2, 4}, {0, 0, 2, 4}, {0, 1, 0, 4}};

    private static final int AGAT_LINES = 256;
    private static final int GLYPH = 7;

    /** The offset of row y of a mode whose even rows are in the first bank of 8 KB and odd rows in the second. */
    private static int bankRow(int row) {
        return (row & 1) * 8192 + (row >> 1) * 64;
    }

    /** A square screen of two points a byte, the high nibble left, each an index into the 16 colours. */
    private static Raster agatNibbles(byte[] dump, int size, int bytesPerRow) {
        Raster raster = new Raster(size, size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int value = dump[y * bytesPerRow + (x >> 1)];
                raster.set(x, y, AGAT_COLOURS[(x & 1) == 0 ? (value >> 4) & 0x0F : value & 0x0F]);
            }
        }
        return raster;
    }

    /** A screen of a point a bit, the high bit left, in two colours. */
    private static Raster agatBits(byte[] dump, int width, RowOffset offset, int[] colours) {
        Raster raster = new Raster(width, AGAT_LINES);
        for (int y = 0; y < AGAT_LINES; y++) {
            for (int x = 0; x < width; x++) {
                int value = dump[offset.of(y) + (x >> 3)];
                raster.set(x, y, colours[(value >> (7 - (x & 7))) & 1]);
            }
        }
        return raster;
    }

    private static Raster agat9Colour(byte[] dump) {
        int[] palette = AGAT9_FOUR[dump[16384] & 3];
        Raster raster = new Raster(256, AGAT_LINES);
        for (int y = 0; y < AGAT_LINES; y++) {
            for (int x = 0; x < 256; x++) {
                int value = dump[bankRow(y) + (x >> 2)];
                raster.set(x, y, AGAT_COLOURS[palette[(value >> ((3 - (x & 3)) * 2)) & 3]]);
            }
        }
        return raster;
    }

    /**
     * 32 columns of characters in the colours of their attributes, 7 points wide, between black sides of 16 points: the
     * colour is bits 0–2 of the attribute with bit 4 as bit 3; bit 5 shows the character as it is, bit 3 makes it blink,
     * drawn in the phase it is shown as it is; otherwise it is inverted.
     */
    private static Raster agatText32(byte[] dump, Font font) {
        Raster raster = new Raster(256, AGAT_LINES);
        int left = (256 - 32 * GLYPH) / 2;
        for (int y = 0; y < AGAT_LINES; y++) {
            for (int column = 0; column < 32; column++) {
                int at = (y / 8) * 64 + column * 2;
                int attribute = dump[at + 1] & 0xFF;
                int colour = AGAT_COLOURS[(attribute & 0x07) | (attribute & 0x10) >> 1];
                boolean asItIs = (attribute & 0x28) != 0;
                for (int point = 0; point < GLYPH; point++) {
                    boolean on = font.point(dump[at] & 0xFF, y % 8, point, true) == asItIs;
                    raster.set(left + column * GLYPH + point, y, on ? colour : BLACK);
                }
            }
        }
        return raster;
    }

    /** 64 columns of characters in two colours, 7 points wide, between black sides of 32 points. */
    private static Raster agatText64(byte[] dump, Font font, int[] colours) {
        Raster raster = new Raster(512, AGAT_LINES);
        int left = (512 - 64 * GLYPH) / 2;
        for (int y = 0; y < AGAT_LINES; y++) {
            for (int column = 0; column < 64; column++) {
                int code = dump[(y / 8) * 64 + column] & 0xFF;
                for (int point = 0; point < GLYPH; point++) {
                    raster.set(
                            left + column * GLYPH + point, y, colours[font.point(code, y % 8, point, false) ? 1 : 0]);
                }
            }
        }
        return raster;
    }

    // The Apple II mode of the Agat-9 (docs/formats/a2t.md, a2h.md, a2x.md)

    private static final int APPLE_WIDTH = 280;
    private static final int APPLE_LINES = 192;
    private static final int APPLE_TOP = (AGAT_LINES - APPLE_LINES) / 2;
    /** The offset of a page the screenshot has not. */
    private static final int NONE = -1;

    /**
     * The Apple II picture of 192 lines amid the 256 of the Agat: the graphics page at its offset down to the line the
     * text takes over, the text page at its offset under it; {@link #NONE} for a page there is not.
     */
    private static Raster apple(byte[] dump, int graphics, int text, int[] colours, int graphicsLines) {
        Raster raster = new Raster(APPLE_WIDTH, AGAT_LINES);
        for (int line = 0; line < APPLE_LINES; line++) {
            int y = APPLE_TOP + line;
            if (graphics != NONE && line < graphicsLines) {
                appleGraphicsLine(dump, graphics, line, raster, y);
            } else if (text != NONE) {
                appleTextLine(dump, text, line, colours, raster, y);
            }
        }
        return raster;
    }

    private static void appleTextLine(byte[] dump, int page, int line, int[] colours, Raster raster, int y) {
        int row = line / 8;
        int address = page + (row & 7) * 128 + (row >> 3) * 40;
        for (int column = 0; column < 40; column++) {
            int value = dump[address + column] & 0xFF;
            // Inverse (00) and blinking (01) characters are the glyphs of 80–BF; a blinking one is drawn as shown.
            boolean inverse = value >> 6 == 0;
            int code = value >> 6 <= 1 ? (value & 0x3F) + 0x80 : value;
            for (int point = 0; point < GLYPH; point++) {
                boolean on = Font.AGAT9.point(code, line % 8, point, false) != inverse;
                raster.set(column * GLYPH + point, y, colours[on ? 1 : 0]);
            }
        }
    }

    /** The colour of a lone point of the Apple II graphics, by the evenness of its column and bit 7 of its byte. */
    private static final int[][] APPLE_COLOURS = {
        {AGAT_COLOURS[5], AGAT_COLOURS[4]},
        {AGAT_COLOURS[2], AGAT_COLOURS[1]},
    };

    /** A lone point takes a colour, two neighbours are both white, as eCat draws it. */
    private static void appleGraphicsLine(byte[] dump, int page, int line, Raster raster, int y) {
        int address = page + (line & 7) * 1024 + ((line >> 3) & 7) * 128 + (line >> 6) * 40;
        boolean previous = false;
        for (int column = 0; column < 40; column++) {
            int value = dump[address + column] & 0xFF;
            int high = value >> 7;
            for (int bit = 0; bit < GLYPH; bit++) {
                int x = column * GLYPH + bit;
                boolean on = ((value >> bit) & 1) != 0;
                if (!on) {
                    raster.set(x, y, BLACK);
                } else if (previous) {
                    raster.set(x - 1, y, WHITE);
                    raster.set(x, y, WHITE);
                } else {
                    raster.set(x, y, APPLE_COLOURS[x & 1][high]);
                }
                previous = on;
            }
        }
    }

    @FunctionalInterface
    private interface RowOffset {
        int of(int row);
    }

    /** The character generator of a model, read from its ROM. */
    private static final class Font {

        static final Font AGAT7 = new Font("/screens/agat7-font.rom", true);
        static final Font AGAT9 = new Font("/screens/agat9-font.rom", false);

        private final byte[] rom;
        private final boolean agat7;

        private Font(String resource, boolean agat7) {
            this.agat7 = agat7;
            try (InputStream in = Objects.requireNonNull(NativeScreens.class.getResourceAsStream(resource), resource)) {
                rom = in.readAllBytes();
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read the font " + resource, e);
            }
        }

        /**
         * Whether the point of the line of the character is set. A glyph is 7 points of a byte, the left one its high
         * bit: bits 7–1 in the 32 columns of the Agat-7, bits 6–0 in any other mode, as eCat reads them.
         */
        boolean point(int code, int line, int point, boolean wide) {
            int bits = rom[code * 8 + line] & 0xFF;
            int bit = (agat7 && wide ? 7 : 6) - point;
            return ((bits >> bit) & 1) != 0;
        }
    }
}
