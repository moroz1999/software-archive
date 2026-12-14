package com.archive.backend.shared.domain.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The kinds of files the archive tells by their first bytes, whatever their names say. */
class FileSignatureTest {

    private static byte[] bytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            bytes[i] = (byte) values[i];
        }
        return bytes;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    void tellsPictures() {
        assertThat(FileSignature.of(bytes(0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')))
                .contains(FileSignature.PNG);
        assertThat(FileSignature.of(bytes(0xFF, 0xD8, 0xFF, 0xE0))).contains(FileSignature.JPEG);
        assertThat(FileSignature.of(ascii("GIF87a"))).contains(FileSignature.GIF);
        assertThat(FileSignature.of(ascii("GIF89a"))).contains(FileSignature.GIF);
        assertThat(FileSignature.of(ascii("RIFF\0\0\0\0WEBPVP8 "))).contains(FileSignature.WEBP);
        assertThat(FileSignature.of(ascii("BM:\0\0\0"))).contains(FileSignature.BMP);
    }

    @Test
    void tellsArchives() {
        assertThat(FileSignature.of(bytes('P', 'K', 3, 4))).contains(FileSignature.ZIP);
        assertThat(FileSignature.of(bytes('P', 'K', 5, 6))).contains(FileSignature.ZIP);
        assertThat(FileSignature.of(bytes('P', 'K', 7, 8))).contains(FileSignature.ZIP);
        assertThat(FileSignature.of(bytes('R', 'a', 'r', '!', 0x1A, 0x07, 0x00)))
                .contains(FileSignature.RAR);
        assertThat(FileSignature.of(bytes('R', 'a', 'r', '!', 0x1A, 0x07, 0x01, 0x00)))
                .contains(FileSignature.RAR);
        assertThat(FileSignature.of(bytes('R', 'E', '~', '^'))).contains(FileSignature.RAR);
        assertThat(FileSignature.of(bytes('7', 'z', 0xBC, 0xAF, 0x27, 0x1C, 0, 4)))
                .contains(FileSignature.SEVEN_ZIP);
    }

    @Test
    void tellsDocuments() {
        assertThat(FileSignature.of(ascii("%PDF-1.4\n"))).contains(FileSignature.PDF);
        assertThat(FileSignature.of(ascii("AT&TFORM\0\0\0\0DJVM"))).contains(FileSignature.DJVU);
        assertThat(FileSignature.of(ascii("AT&TFORM\0\0\0\0DJVU"))).contains(FileSignature.DJVU);
        assertThat(FileSignature.of(bytes(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)))
                .contains(FileSignature.OLE2);
        assertThat(FileSignature.of(ascii("{\\rtf1\\ansi"))).contains(FileSignature.RTF);
    }

    @Test
    void tellsNothingOfOtherBytes() {
        assertThat(FileSignature.of(ascii("LOAD \"\" and press any key."))).isEmpty();
        assertThat(FileSignature.of(ascii("AT&TFORM\0\0\0\0XXXX"))).isEmpty();
        assertThat(FileSignature.of(bytes('P', 'K'))).isEmpty();
        assertThat(FileSignature.of(new byte[0])).isEmpty();
    }
}
