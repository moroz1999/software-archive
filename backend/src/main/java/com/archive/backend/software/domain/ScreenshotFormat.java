package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The formats a screenshot may be in (docs/domain/software.md#screenshots), each known by its code: pictures, and the
 * native screenshots, one for each video mode of a machine (docs/formats), whose code is the extension of their files and
 * whose size is fixed.
 */
@ValueObject
public enum ScreenshotFormat {
    PNG("png", 0),
    JPEG("jpeg", 0),
    GIF("gif", 0),
    WEBP("webp", 0),
    BMP("bmp", 0),
    VECTOR_256("v6c", 32768 + 16 + 2),
    VECTOR_512("v6h", 32768 + 16 + 2),
    BK_MONO("bkm", 16384 + 2),
    BK0010_COLOUR("bkc", 16384 + 2),
    BK0011_COLOUR("bk11", 16384 + 2 + 1),
    AGAT7_LOW("a7l", 2048),
    AGAT7_MIDDLE("a7m", 8192),
    AGAT7_HIGH("a7h", 8192),
    AGAT7_TEXT32("a7t", 2048),
    AGAT7_TEXT64("a7w", 2048 + 1),
    AGAT9_COLOUR("a9c", 16384 + 1),
    AGAT9_MIDDLE("a9m", 8192),
    AGAT9_MONO("a9h", 8192 + 1),
    AGAT9_DOUBLE("a9d", 16384 + 1),
    AGAT9_TEXT32("a9t", 2048),
    AGAT9_TEXT64("a9w", 2048 + 1),
    APPLE_TEXT("a2t", 1024 + 1),
    APPLE_GRAPHICS("a2h", 8192),
    APPLE_MIXED("a2x", 8192 + 1024 + 1);

    private final String code;
    /** The size of a native screenshot of the format; 0 for a picture. */
    private final long nativeSize;

    ScreenshotFormat(String code, long nativeSize) {
        this.code = code;
        this.nativeSize = nativeSize;
    }

    public String code() {
        return code;
    }

    /** The screen memory and the registers of a machine rather than a picture. */
    public boolean isNative() {
        return nativeSize > 0;
    }

    /** Whether a native screenshot of the format may be of the size: it is always of one. */
    public boolean fitsNative(long size) {
        return size == nativeSize;
    }

    public static ScreenshotFormat fromCode(String code) {
        return Arrays.stream(values())
                .filter(format -> format.code.equals(code))
                .findFirst()
                .orElseThrow(() ->
                        new InvalidValueException("screenshot.format-invalid", "The screenshot format is unknown."));
    }

    /** The native format a file of the name is in, told by its extension; none for any other name. */
    public static Optional<ScreenshotFormat> nativeOf(ScreenshotFileName name) {
        String extension =
                name.value().substring(name.value().lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(format -> format.isNative() && format.code.equals(extension))
                .findFirst();
    }
}
