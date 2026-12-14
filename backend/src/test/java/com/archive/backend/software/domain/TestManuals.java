package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.file.FileSignature;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/** Manuals of every format, as tests upload them. */
public final class TestManuals {

    private TestManuals() {}

    public static byte[] pdf() {
        return "%PDF-1.4\n%manual".getBytes(StandardCharsets.ISO_8859_1);
    }

    public static byte[] djvu() {
        return "AT&TFORM\0\0\0\0DJVMDIRM".getBytes(StandardCharsets.ISO_8859_1);
    }

    public static byte[] doc() {
        return new byte[] {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1, 0};
    }

    public static byte[] zip() {
        return new byte[] {'P', 'K', 3, 4, 20, 0, 0, 0};
    }

    public static byte[] rar() {
        return new byte[] {'R', 'a', 'r', '!', 0x1A, 0x07, 0x00, 0};
    }

    public static byte[] sevenZip() {
        return new byte[] {'7', 'z', (byte) 0xBC, (byte) 0xAF, 0x27, 0x1C, 0, 4};
    }

    public static byte[] rtf() {
        return "{\\rtf1\\ansi Elite}".getBytes(StandardCharsets.ISO_8859_1);
    }

    public static byte[] text() {
        return "LOAD \"\" and press any key.".getBytes(StandardCharsets.ISO_8859_1);
    }

    /** The manual of the bytes in a file of the name, as an upload hands it over. */
    public static ManualUpload upload(byte[] bytes, String name) {
        return ManualUpload.of(
                Arrays.copyOf(bytes, Math.min(bytes.length, FileSignature.HEAD_BYTES)),
                bytes.length,
                new ManualFileName(name),
                () -> new ByteArrayInputStream(bytes));
    }

    /** A manual the software keeps, the nth of a test. */
    public static Manual manual(int n) {
        return new Manual(
                new ManualId(UUID.fromString("00000000-0000-0000-0077-%012d".formatted(n))),
                ManualFormat.PDF,
                new ManualFileName("manual-" + n + ".pdf"),
                100L * n);
    }
}
