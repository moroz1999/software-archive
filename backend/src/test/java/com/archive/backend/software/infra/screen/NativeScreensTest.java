package com.archive.backend.software.infra.screen;

import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.software.domain.ScreenshotFormat;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Every native screenshot drawn in the resolution of its own mode, as its emulator shows it (docs/formats): the size of
 * the picture and the colours of the points that tell how its memory and registers are read.
 */
class NativeScreensTest {

    private static final int BLACK = 0x000000;
    private static final int WHITE = 0xFFFFFF;

    private static Raster render(ScreenshotFormat format, byte[] dump) {
        return NativeScreens.render(format, dump);
    }

    private static void assertSize(Raster raster, int width, int height) {
        assertThat(raster.width()).as("width").isEqualTo(width);
        assertThat(raster.height()).as("height").isEqualTo(height);
    }

    private static void assertPoint(Raster raster, int x, int y, int rgb) {
        assertThat(String.format("%06X", raster.rgb(x, y)))
                .as("the point %d, %d", x, y)
                .isEqualTo(String.format("%06X", rgb));
    }

    @Nested
    class Vector {

        private static final int SCREEN = 32768;
        private static final int Y = 0;
        private static final int R = 8192;
        private static final int B = 24576;

        private static byte[] dump() {
            byte[] dump = new byte[SCREEN + 16 + 2];
            dump[SCREEN + 16] = (byte) 0xFF;
            return dump;
        }

        private static void palette(byte[] dump, int index, int value) {
            dump[SCREEN + index] = (byte) value;
        }

        private static void border(byte[] dump, int index) {
            dump[SCREEN + 17] = (byte) index;
        }

        @Test
        void drawsTheModeOf256PointsInsideItsBorder() {
            byte[] dump = dump();
            palette(dump, 5, 0b00_000_111);
            border(dump, 5);
            palette(dump, 8, 0b11_000_000);
            // Plane 8000, column 0, row 255: with the scroll of a reset the top line is row 255.
            dump[Y + 255] = (byte) 0x80;

            Raster raster = render(ScreenshotFormat.VECTOR_256, dump);

            assertSize(raster, 312, 288);
            assertPoint(raster, 0, 0, 0xFF0000);
            assertPoint(raster, 27, 16, 0xFF0000);
            assertPoint(raster, 28, 15, 0xFF0000);
            assertPoint(raster, 28, 16, 0x0000FF);
            assertPoint(raster, 29, 16, BLACK);
            assertPoint(raster, 284, 272, 0xFF0000);
        }

        @Test
        void readsTheBitsOfAPointFromTheFourPlanesAndItsColourFromThePaletteByte() {
            byte[] dump = dump();
            // Index 0b1101: planes 8000, A000 and E000.
            dump[Y + 255] = (byte) 0x40;
            dump[R + 255] = (byte) 0x40;
            dump[B + 255] = (byte) 0x40;
            palette(dump, 13, 0b01_101_011);

            Raster raster = render(ScreenshotFormat.VECTOR_256, dump);

            // Red 3 and green 5 of 7 repeat their bits, blue 1 of 3 is 0x55.
            assertPoint(raster, 29, 16, 0x6DB655);
        }

        @Test
        void movesTheRowsByTheScroll() {
            byte[] dump = dump();
            dump[SCREEN + 16] = 0x10;
            palette(dump, 8, 0b00_111_000);
            // Line y shows row (scroll - y): line 1 shows row 0x0F, in column 1.
            dump[Y + 256 + 0x0F] = (byte) 0x80;

            Raster raster = render(ScreenshotFormat.VECTOR_256, dump);

            assertPoint(raster, 28 + 8, 16 + 1, 0x00FF00);
            assertPoint(raster, 28 + 8, 16, BLACK);
        }

        @Test
        void drawsTheModeOf512PointsTwoPointsOfABitAndItsBorderInTurns() {
            byte[] dump = dump();
            // Border 0b0110: its points take 0b0100 and 0b0010 in turns.
            border(dump, 0b0110);
            palette(dump, 0b0100, 0b11_000_000);
            palette(dump, 0b0010, 0b00_000_111);
            // Index 0b1001 of the first bit: the left point 0b01, the right 0b1000.
            dump[Y + 255] = (byte) 0x80;
            dump[B + 255] = (byte) 0x80;
            palette(dump, 0b0001, 0b00_111_000);
            palette(dump, 0b1000, 0b00_111_111);

            Raster raster = render(ScreenshotFormat.VECTOR_512, dump);

            assertSize(raster, 624, 288);
            assertPoint(raster, 0, 0, 0x0000FF);
            assertPoint(raster, 1, 0, 0xFF0000);
            assertPoint(raster, 55, 16, 0xFF0000);
            assertPoint(raster, 56, 16, 0x00FF00);
            assertPoint(raster, 57, 16, 0xFFFF00);
            assertPoint(raster, 58, 16, BLACK);
            assertPoint(raster, 568, 16, 0x0000FF);
        }
    }

    @Nested
    class Bk {

        private static final int SCREEN = 16384;

        /** The scroll of a reset, 0330, with the whole screen shown. */
        private static byte[] dump(int extra) {
            byte[] dump = new byte[SCREEN + 2 + extra];
            dump[SCREEN] = (byte) 0330;
            dump[SCREEN + 1] = 0x02;
            return dump;
        }

        @Test
        void drawsTheBlackAndWhiteMonitorAPointABitTheLowBitLeft() {
            byte[] dump = dump(0);
            dump[0] = 0x01;
            dump[64 * 255 + 63] = (byte) 0x80;

            Raster raster = render(ScreenshotFormat.BK_MONO, dump);

            assertSize(raster, 512, 256);
            assertPoint(raster, 0, 0, WHITE);
            assertPoint(raster, 1, 0, BLACK);
            assertPoint(raster, 511, 255, WHITE);
        }

        @Test
        void movesTheRowsByTheScrollAndShowsAQuarterOfTheScreenWithoutBit9() {
            byte[] dump = dump(0);
            dump[SCREEN] = (byte) 0331;
            dump[64] = 0x01;
            dump[64 * 101] = 0x01;

            Raster whole = render(ScreenshotFormat.BK_MONO, dump);
            dump[SCREEN + 1] = 0;
            Raster quarter = render(ScreenshotFormat.BK_MONO, dump);

            assertPoint(whole, 0, 0, WHITE);
            assertPoint(whole, 0, 100, WHITE);
            assertPoint(quarter, 0, 0, WHITE);
            assertPoint(quarter, 0, 100, BLACK);
        }

        @Test
        void drawsTheColourMonitorOfTheBk0010TwoBitsAPointInItsOnePalette() {
            byte[] dump = dump(0);
            dump[0] = 0b0010_1101;

            Raster raster = render(ScreenshotFormat.BK0010_COLOUR, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 0, 0, 0x0000FF);
            assertPoint(raster, 1, 0, 0xFF0000);
            assertPoint(raster, 2, 0, 0x00FF00);
            assertPoint(raster, 3, 0, BLACK);
        }

        @Test
        void drawsTheColourMonitorOfTheBk0011InThePaletteOfTheScreenshot() {
            byte[] dump = dump(1);
            dump[0] = 0b0010_1101;
            dump[SCREEN + 2] = 1;

            Raster raster = render(ScreenshotFormat.BK0011_COLOUR, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 0, 0, 0xFFFF00);
            assertPoint(raster, 1, 0, 0xFF0000);
            assertPoint(raster, 2, 0, 0xFF00FF);
        }
    }

    @Nested
    class Agat {

        private static final int RED = 0xD90000;
        private static final int GREEN = 0x00D900;
        private static final int BLUE = 0x0000D9;
        private static final int LIGHT_RED = 0xFF2626;
        /** The character А: its line 1 in the font of the Agat-7, its line 0 in that of the Agat-9. */
        private static final int A = 0xC1;

        @Test
        void drawsTheLowResolutionOfTheAgat7TwoPointsAByteTheHighNibbleLeft() {
            byte[] dump = new byte[2048];
            dump[0] = 0x1F;
            dump[32] = (byte) 0x90;

            Raster raster = render(ScreenshotFormat.AGAT7_LOW, dump);

            assertSize(raster, 64, 64);
            assertPoint(raster, 0, 0, RED);
            assertPoint(raster, 1, 0, WHITE);
            assertPoint(raster, 0, 1, LIGHT_RED);
        }

        @Test
        void drawsTheMiddleResolutionOfTheAgat7() {
            byte[] dump = new byte[8192];
            dump[64] = 0x24;

            Raster raster = render(ScreenshotFormat.AGAT7_MIDDLE, dump);

            assertSize(raster, 128, 128);
            assertPoint(raster, 0, 1, GREEN);
            assertPoint(raster, 1, 1, BLUE);
        }

        @Test
        void drawsTheHighResolutionOfTheAgat7InBlackAndWhiteTheHighBitLeft() {
            byte[] dump = new byte[8192];
            dump[0] = (byte) 0x80;
            dump[32 * 255 + 31] = 0x01;

            Raster raster = render(ScreenshotFormat.AGAT7_HIGH, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 0, 0, WHITE);
            assertPoint(raster, 1, 0, BLACK);
            assertPoint(raster, 255, 255, WHITE);
        }

        @Test
        void drawsTheText32OfTheAgat7InTheColoursOfTheAttributesBetweenBlackSides() {
            byte[] dump = new byte[2048];
            // А shown as it is in red, then a space inverted in light red.
            dump[0] = (byte) A;
            dump[1] = 0x21;
            dump[2] = 0x20;
            dump[3] = 0x11;

            Raster raster = render(ScreenshotFormat.AGAT7_TEXT32, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 0, 1, BLACK);
            assertPoint(raster, 16 + 2, 1, RED);
            assertPoint(raster, 16 + 3, 1, BLACK);
            assertPoint(raster, 16 + 7, 0, LIGHT_RED);
            assertPoint(raster, 255, 0, BLACK);
        }

        @Test
        void drawsTheText64OfTheAgat7InvertedByItsByte() {
            byte[] dump = new byte[2049];
            dump[0] = (byte) A;

            Raster shown = render(ScreenshotFormat.AGAT7_TEXT64, dump);
            dump[2048] = 1;
            Raster inverted = render(ScreenshotFormat.AGAT7_TEXT64, dump);

            assertSize(shown, 512, 256);
            assertPoint(shown, 32 + 1, 1, WHITE);
            assertPoint(shown, 32, 1, BLACK);
            assertPoint(inverted, 32 + 1, 1, BLACK);
            assertPoint(inverted, 32, 1, WHITE);
            assertPoint(inverted, 0, 0, BLACK);
        }

        @Test
        void drawsTheColourHighResolutionOfTheAgat9FromTwoBanksInItsPalette() {
            byte[] dump = new byte[16385];
            dump[0] = 0b01_10_11_00;
            dump[8192] = (byte) 0b11_00_00_00;

            Raster raster = render(ScreenshotFormat.AGAT9_COLOUR, dump);
            dump[16384] = 1;
            Raster second = render(ScreenshotFormat.AGAT9_COLOUR, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 0, 0, RED);
            assertPoint(raster, 1, 0, GREEN);
            assertPoint(raster, 2, 0, BLUE);
            assertPoint(raster, 3, 0, BLACK);
            assertPoint(raster, 0, 1, BLUE);
            assertPoint(second, 3, 0, WHITE);
        }

        @Test
        void drawsTheColourMiddleResolutionOfTheAgat9() {
            byte[] dump = new byte[8192];
            dump[64] = 0x24;

            Raster raster = render(ScreenshotFormat.AGAT9_MIDDLE, dump);

            assertSize(raster, 128, 128);
            assertPoint(raster, 0, 1, GREEN);
            assertPoint(raster, 1, 1, BLUE);
        }

        @Test
        void drawsTheMonoHighResolutionOfTheAgat9InItsPalette() {
            byte[] dump = new byte[8193];
            dump[0] = (byte) 0x80;

            Raster first = render(ScreenshotFormat.AGAT9_MONO, dump);
            dump[8192] = 1;
            Raster second = render(ScreenshotFormat.AGAT9_MONO, dump);
            dump[8192] = 2;
            Raster third = render(ScreenshotFormat.AGAT9_MONO, dump);

            assertSize(first, 256, 256);
            assertPoint(first, 0, 0, WHITE);
            assertPoint(first, 1, 0, BLACK);
            assertPoint(second, 0, 0, BLACK);
            assertPoint(second, 1, 0, WHITE);
            assertPoint(third, 0, 0, GREEN);
        }

        @Test
        void drawsTheDoubleHighResolutionOfTheAgat9FromTwoBanks() {
            byte[] dump = new byte[16385];
            dump[8192 + 63] = 0x01;

            Raster raster = render(ScreenshotFormat.AGAT9_DOUBLE, dump);

            assertSize(raster, 512, 256);
            assertPoint(raster, 511, 1, WHITE);
            assertPoint(raster, 511, 0, BLACK);
        }

        @Test
        void drawsTheText32OfTheAgat9WithItsOwnFont() {
            byte[] dump = new byte[2048];
            dump[0] = (byte) A;
            dump[1] = 0x21;

            Raster raster = render(ScreenshotFormat.AGAT9_TEXT32, dump);

            assertSize(raster, 256, 256);
            assertPoint(raster, 16 + 6, 0, RED);
            assertPoint(raster, 16 + 3, 0, BLACK);
        }

        @Test
        void drawsTheText64OfTheAgat9InItsPalette() {
            byte[] dump = new byte[2049];
            dump[0] = (byte) A;

            Raster first = render(ScreenshotFormat.AGAT9_TEXT64, dump);
            dump[2048] = 1;
            Raster second = render(ScreenshotFormat.AGAT9_TEXT64, dump);

            assertSize(first, 512, 256);
            assertPoint(first, 32 + 6, 0, WHITE);
            assertPoint(first, 32 + 3, 0, BLACK);
            assertPoint(second, 32 + 6, 0, BLACK);
            assertPoint(second, 32 + 3, 0, WHITE);
        }

        @Test
        void drawsTheAppleTextIn192LinesAmidTheScreenInverseCharactersInverted() {
            byte[] dump = new byte[1025];
            dump[0] = (byte) A;
            // The inverse 0 is the glyph of 0x80; row 1 of the text starts at 128.
            dump[128] = 0x00;

            Raster raster = render(ScreenshotFormat.APPLE_TEXT, dump);

            assertSize(raster, 280, 256);
            assertPoint(raster, 6, 0, BLACK);
            assertPoint(raster, 6, 32, WHITE);
            assertPoint(raster, 3, 32, BLACK);
            assertPoint(raster, 0, 40, WHITE);
            assertPoint(raster, 3, 40, BLACK);
        }

        @Test
        void drawsTheAppleGraphicsColouringALonePointAndWhiteningNeighbours() {
            byte[] dump = new byte[8192];
            dump[0] = 0x01;
            dump[1] = (byte) 0x81;
            // Line 1 starts at 1024.
            dump[1024] = 0x03;

            Raster raster = render(ScreenshotFormat.APPLE_GRAPHICS, dump);

            assertSize(raster, 280, 256);
            assertPoint(raster, 0, 31, BLACK);
            assertPoint(raster, 0, 32, 0xD900D9);
            assertPoint(raster, 7, 32, RED);
            assertPoint(raster, 0, 33, WHITE);
            assertPoint(raster, 1, 33, WHITE);
        }

        @Test
        void drawsTheMixedAppleModeWithFourRowsOfTextUnderTheGraphics() {
            byte[] dump = new byte[9217];
            // Line 160 of the graphics (at 592 of its page) is hidden under row 20 of the text, at 592 of the text
            // page.
            dump[4 * 128 + 2 * 40] = 0x7F;
            dump[8192 + 592] = (byte) A;
            dump[0] = 0x01;

            Raster raster = render(ScreenshotFormat.APPLE_MIXED, dump);

            assertSize(raster, 280, 256);
            assertPoint(raster, 0, 32, 0xD900D9);
            assertPoint(raster, 6, 32 + 160, WHITE);
            assertPoint(raster, 0, 32 + 160, BLACK);
        }
    }
}
