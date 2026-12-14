package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.file.FileContent;
import com.archive.backend.shared.domain.file.FileSignature;

/**
 * The picture of a screenshot as uploaded, kept byte for byte, of at most {@link #MAX_BYTES}
 * (docs/domain/software.md#screenshots): a native screenshot of a machine by the extension of its file and of the one size
 * of its format, anything else a PNG, JPEG, GIF, WebP or BMP by its content. It is judged by its first bytes and
 * its size; the whole picture is only streamed to where it is kept.
 */
@ValueObject
public final class ScreenshotImage {

    public static final int MAX_BYTES = 10 * 1024 * 1024;

    /** As many first bytes as the longest signature needs. */
    public static final int HEAD_BYTES = FileSignature.HEAD_BYTES;

    private final ScreenshotFormat format;
    private final ScreenshotFileName name;
    private final long size;
    private final FileContent content;

    private ScreenshotImage(ScreenshotFormat format, ScreenshotFileName name, long size, FileContent content) {
        this.format = format;
        this.name = name;
        this.size = size;
        this.content = content;
    }

    /**
     * The picture of the content, its format told by its first bytes ({@link #HEAD_BYTES} of them, or all when it is
     * shorter) and its size checked before anything is read further.
     */
    public static ScreenshotImage of(byte[] head, long size, ScreenshotFileName name, FileContent content) {
        if (size > MAX_BYTES) {
            throw new ScreenshotTooLargeException();
        }
        ScreenshotFormat format = ScreenshotFormat.nativeOf(name)
                .map(screen -> nativeScreen(screen, size))
                .orElseGet(() -> formatOf(head));
        return new ScreenshotImage(format, name, size, content);
    }

    private static ScreenshotFormat nativeScreen(ScreenshotFormat format, long size) {
        if (!format.fitsNative(size)) {
            throw new ScreenshotFormatUnsupportedException();
        }
        return format;
    }

    /** The format by the signature the picture starts with. */
    private static ScreenshotFormat formatOf(byte[] head) {
        return switch (FileSignature.of(head).orElseThrow(ScreenshotFormatUnsupportedException::new)) {
            case PNG -> ScreenshotFormat.PNG;
            case JPEG -> ScreenshotFormat.JPEG;
            case GIF -> ScreenshotFormat.GIF;
            case WEBP -> ScreenshotFormat.WEBP;
            case BMP -> ScreenshotFormat.BMP;
            case ZIP, RAR, SEVEN_ZIP, PDF, DJVU, OLE2, RTF -> throw new ScreenshotFormatUnsupportedException();
        };
    }

    public ScreenshotFormat format() {
        return format;
    }

    /** The name of the file the picture came in. */
    public ScreenshotFileName name() {
        return name;
    }

    /** The size of the picture in bytes. */
    public long size() {
        return size;
    }

    /** The bytes of the picture as uploaded. */
    public FileContent content() {
        return content;
    }
}
