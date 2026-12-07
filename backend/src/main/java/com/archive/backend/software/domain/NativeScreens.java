package com.archive.backend.software.domain;

/**
 * The sizes of the native screenshots (docs/features/screenshots.md#native-screenshots): the screen memory of a machine
 * and the registers its picture needs. The memory an Agat shows depends on its video mode, named in the header.
 */
final class NativeScreens {

    /** The screen memory of the Vector-06C, its palette of 16 colours, the scroll, the border colour and the mode. */
    private static final long VECTOR = 32768 + 16 + 3;

    /** A screen page of the BK, its scroll register of two bytes, the palette and the monitor. */
    private static final long BK = 16384 + 4;

    /** The model, the mode port, the palette and the Apple II switches of the Agat. */
    private static final int AGAT_HEADER = 4;

    private static final int AGAT_MODE = 0x83;
    private static final int APPLE_MODE = 0x01;
    private static final int TEXT_OR_LOW_GRAPHICS = 2048;
    private static final int GRAPHICS = 8192;
    private static final int TWO_BANKS = 16384;
    private static final int APPLE_TEXT_AND_GRAPHICS = 1024 + 8192;

    private NativeScreens() {}

    /** Whether the screenshot of the format, with these first bytes, has the size its format gives it. */
    static boolean fits(ScreenshotFormat format, byte[] head, long size) {
        return switch (format) {
            case VECTOR_SCREEN -> size == VECTOR;
            case BK_SCREEN -> size == BK;
            case AGAT_SCREEN -> head.length >= AGAT_HEADER && size == AGAT_HEADER + agatMemory(head);
            default -> false;
        };
    }

    /** The memory the Agat shows in the mode of the header; 0 for a model or a mode there is not. */
    private static int agatMemory(byte[] header) {
        int model = header[0];
        int mode = header[1] & AGAT_MODE;
        boolean apple = (header[3] & APPLE_MODE) != 0;
        if (model == 7 && !apple) {
            return switch (mode) {
                case 0x00, 0x02, 0x82 -> TEXT_OR_LOW_GRAPHICS;
                case 0x01, 0x03 -> GRAPHICS;
                default -> 0;
            };
        }
        if (model == 9) {
            if (apple) {
                return APPLE_TEXT_AND_GRAPHICS;
            }
            return switch (mode) {
                case 0x02, 0x82 -> TEXT_OR_LOW_GRAPHICS;
                case 0x01, 0x81, 0x03 -> GRAPHICS;
                default -> TWO_BANKS;
            };
        }
        return 0;
    }
}
