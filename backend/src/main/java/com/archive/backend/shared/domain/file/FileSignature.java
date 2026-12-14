package com.archive.backend.shared.domain.file;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * The kinds of files the archive tells by their first bytes, whatever their names say: the pictures of screenshots,
 * the archives whose files a release holds, and the documents of manuals.
 */
public enum FileSignature {
    PNG,
    JPEG,
    GIF,
    WEBP,
    BMP,
    ZIP,
    /** RAR 1.5 and later, and the old RAR 1.4. */
    RAR,
    SEVEN_ZIP,
    PDF,
    /** A DjVu document of one page or of many. */
    DJVU,
    /** The compound file of the old Microsoft Office documents. */
    OLE2,
    RTF;

    /** As many first bytes as the longest signature needs: DjVu names itself at bytes 12 to 15. */
    public static final int HEAD_BYTES = 16;

    /** The kind of file the bytes start with; none for any other. */
    public static Optional<FileSignature> of(byte[] head) {
        return Arrays.stream(values())
                .filter(signature -> signature.matches(head))
                .findFirst();
    }

    private boolean matches(byte[] head) {
        return switch (this) {
            case PNG -> startsWith(head, 0, bytes(0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'));
            case JPEG -> startsWith(head, 0, bytes(0xFF, 0xD8, 0xFF));
            case GIF -> startsWith(head, 0, ascii("GIF87a")) || startsWith(head, 0, ascii("GIF89a"));
            case WEBP -> startsWith(head, 0, ascii("RIFF")) && startsWith(head, 8, ascii("WEBP"));
            case BMP -> startsWith(head, 0, ascii("BM"));
            case ZIP ->
                startsWith(head, 0, bytes('P', 'K', 3, 4))
                        || startsWith(head, 0, bytes('P', 'K', 5, 6))
                        || startsWith(head, 0, bytes('P', 'K', 7, 8));
            case RAR ->
                startsWith(head, 0, bytes('R', 'a', 'r', '!', 0x1A, 0x07)) || startsWith(head, 0, ascii("RE~^"));
            case SEVEN_ZIP -> startsWith(head, 0, bytes('7', 'z', 0xBC, 0xAF, 0x27, 0x1C));
            case PDF -> startsWith(head, 0, ascii("%PDF-"));
            case DJVU ->
                startsWith(head, 0, ascii("AT&TFORM"))
                        && (startsWith(head, 12, ascii("DJVU")) || startsWith(head, 12, ascii("DJVM")));
            case OLE2 -> startsWith(head, 0, bytes(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1));
            case RTF -> startsWith(head, 0, ascii("{\\rtf"));
        };
    }

    private static boolean startsWith(byte[] bytes, int offset, byte[] signature) {
        return bytes.length >= offset + signature.length
                && Arrays.equals(bytes, offset, offset + signature.length, signature, 0, signature.length);
    }

    private static byte[] bytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            bytes[i] = (byte) values[i];
        }
        return bytes;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}
