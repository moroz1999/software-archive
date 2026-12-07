package com.archive.backend.software.infra.screen;

/** A drawn picture: its points line by line from the top left, each as {@code 0xRRGGBB}. */
public final class Raster {

    private final int width;
    private final int height;
    private final int[] pixels;

    public Raster(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** The colour of the point. */
    public int rgb(int x, int y) {
        return pixels[y * width + x];
    }

    /** Colours the point. */
    public void set(int x, int y, int rgb) {
        pixels[y * width + x] = rgb;
    }
}
