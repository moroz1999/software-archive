package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The formats a screenshot may be in (docs/domain/software.md#screenshots), each known by its code: pictures, and the
 * native screenshots of the machines, whose code is the extension of their files.
 */
@ValueObject
public enum ScreenshotFormat {
    PNG("png", false),
    JPEG("jpeg", false),
    GIF("gif", false),
    WEBP("webp", false),
    BMP("bmp", false),
    VECTOR_SCREEN("vscr", true),
    BK_SCREEN("bkscr", true),
    AGAT_SCREEN("agscr", true);

    private final String code;
    private final boolean nativeScreen;

    ScreenshotFormat(String code, boolean nativeScreen) {
        this.code = code;
        this.nativeScreen = nativeScreen;
    }

    public String code() {
        return code;
    }

    /** The screen memory and the registers of a machine rather than a picture. */
    public boolean isNative() {
        return nativeScreen;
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
                .filter(format -> format.nativeScreen && format.code.equals(extension))
                .findFirst();
    }
}
