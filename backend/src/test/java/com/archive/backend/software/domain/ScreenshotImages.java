package com.archive.backend.software.domain;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Pictures of every format, as tests upload them. */
public final class ScreenshotImages {

    private ScreenshotImages() {}

    public static byte[] png() {
        return new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};
    }

    public static byte[] jpeg() {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16};
    }

    public static byte[] gif() {
        return "GIF89a\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1);
    }

    public static byte[] webp() {
        return "RIFF\u0000\u0000\u0000\u0000WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);
    }

    public static byte[] bmp() {
        return new byte[] {'B', 'M', 0x3A, 0, 0, 0, 0, 0, 0, 0, 0x36, 0};
    }

    public static byte[] text() {
        return "not a picture at all".getBytes(StandardCharsets.ISO_8859_1);
    }

    /** The picture of the bytes, as an upload hands it over. */
    public static ScreenshotImage image(byte[] bytes) {
        return image(bytes, "shot.png");
    }

    /** The picture of the bytes in a file of the name, as an upload hands it over. */
    public static ScreenshotImage image(byte[] bytes, String name) {
        return ScreenshotImage.of(
                Arrays.copyOf(bytes, Math.min(bytes.length, ScreenshotImage.HEAD_BYTES)),
                bytes.length,
                new ScreenshotFileName(name),
                () -> new ByteArrayInputStream(bytes));
    }

    /** A native screenshot of the Vector-06C: its screen memory, palette, scroll, border and mode. */
    public static byte[] vectorScreen() {
        return new byte[32768 + 16 + 3];
    }

    /** A native screenshot of the BK: its screen page, scroll register, palette and monitor. */
    public static byte[] bkScreen() {
        return new byte[16384 + 4];
    }

    /** A native screenshot of the Agat: its header (model, mode, palette, Apple II switches), then the memory shown. */
    public static byte[] agatScreen(int model, int mode, int apple, int memory) {
        byte[] bytes = new byte[4 + memory];
        bytes[0] = (byte) model;
        bytes[1] = (byte) mode;
        bytes[3] = (byte) apple;
        return bytes;
    }

    /** A PNG of exactly the size. */
    public static byte[] pngOf(int size) {
        return Arrays.copyOf(png(), size);
    }
}
