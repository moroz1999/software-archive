package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.file.FileContent;
import com.archive.backend.shared.domain.file.FileSignature;
import java.util.Locale;
import java.util.Optional;

/**
 * A manual as uploaded, kept byte for byte, of at most {@link #MAX_BYTES} (docs/domain/software.md#manuals). Its
 * format is told by its first bytes; a ZIP named as a Word document is one, and a file without any signature is a text
 * when its name says so. The whole file is only streamed to where it is kept.
 */
@ValueObject
public final class ManualUpload {

    public static final long MAX_BYTES = 100L * 1024 * 1024;

    private final ManualFormat format;
    private final ManualFileName name;
    private final long size;
    private final FileContent content;

    private ManualUpload(ManualFormat format, ManualFileName name, long size, FileContent content) {
        this.format = format;
        this.name = name;
        this.size = size;
        this.content = content;
    }

    /**
     * The manual of the content, its format told by its first bytes ({@link FileSignature#HEAD_BYTES} of them, or all
     * when it is shorter) and its name, and its size checked before anything is read further.
     */
    public static ManualUpload of(byte[] head, long size, ManualFileName name, FileContent content) {
        if (size > MAX_BYTES) {
            throw new ManualTooLargeException();
        }
        return new ManualUpload(formatOf(head, extension(name)), name, size, content);
    }

    private static ManualFormat formatOf(byte[] head, String extension) {
        Optional<FileSignature> signature = FileSignature.of(head);
        if (signature.isEmpty()) {
            if (extension.equals("txt")) {
                return ManualFormat.TXT;
            }
            throw new ManualFormatUnsupportedException();
        }
        return switch (signature.get()) {
            case PDF -> ManualFormat.PDF;
            case DJVU -> ManualFormat.DJVU;
            case OLE2 -> ManualFormat.DOC;
            case RTF -> ManualFormat.RTF;
            case ZIP -> extension.equals("docx") ? ManualFormat.DOCX : ManualFormat.ZIP;
            case RAR -> ManualFormat.RAR;
            case SEVEN_ZIP -> ManualFormat.SEVEN_ZIP;
            case PNG, JPEG, GIF, WEBP, BMP -> throw new ManualFormatUnsupportedException();
        };
    }

    private static String extension(ManualFileName name) {
        String value = name.value();
        int dot = value.lastIndexOf('.');
        return dot < 0 ? "" : value.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public ManualFormat format() {
        return format;
    }

    /** The name of the file the manual came in. */
    public ManualFileName name() {
        return name;
    }

    /** The size of the manual in bytes. */
    public long size() {
        return size;
    }

    /** The bytes of the manual as uploaded. */
    public FileContent content() {
        return content;
    }
}
