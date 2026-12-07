package com.archive.backend.software.infra;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The drawings of native screenshots are a cache: drawn by one version of the renderers, they are dropped when another
 * starts, so a better drawing replaces them (docs/features/screenshots.md#native-screenshots).
 */
class ScreenshotRendersTest {

    private static final UUID SHOT = UUID.fromString("00000000-0000-0000-0055-000000000001");

    @Test
    void keepsTheDrawingsOfTheSameVersion(@TempDir Path folder) throws IOException {
        ScreenshotRenders renders = new ScreenshotRenders(folder, 3);
        renders.clearOutdated();
        Path drawing = renders.of("v6c", SHOT);
        Files.createDirectories(drawing.getParent());
        Files.write(drawing, new byte[] {1});

        new ScreenshotRenders(folder, 3).clearOutdated();

        assertThat(drawing).exists();
    }

    @Test
    void dropsTheDrawingsOfAnotherVersion(@TempDir Path folder) throws IOException {
        ScreenshotRenders old = new ScreenshotRenders(folder, 2);
        old.clearOutdated();
        Path drawing = old.of("v6c", SHOT);
        Files.createDirectories(drawing.getParent());
        Files.write(drawing, new byte[] {1});

        ScreenshotRenders current = new ScreenshotRenders(folder, 3);
        current.clearOutdated();

        assertThat(drawing).doesNotExist();
        assertThat(current.of("v6c", SHOT)).isEqualTo(folder.resolve("v6c").resolve(SHOT + ".webp"));
    }
}
