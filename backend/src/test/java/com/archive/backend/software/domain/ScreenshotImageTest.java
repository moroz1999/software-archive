package com.archive.backend.software.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.shared.domain.error.RuleViolationException;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class ScreenshotImageTest {

    private static final ScreenshotFileName NAME = new ScreenshotFileName("shot.png");

    @Test
    void tellsTheFormatByTheContent() {
        assertThat(ScreenshotImages.image(ScreenshotImages.png()).format()).isEqualTo(ScreenshotFormat.PNG);
        assertThat(ScreenshotImages.image(ScreenshotImages.jpeg()).format()).isEqualTo(ScreenshotFormat.JPEG);
        assertThat(ScreenshotImages.image(ScreenshotImages.gif()).format()).isEqualTo(ScreenshotFormat.GIF);
        assertThat(ScreenshotImages.image(ScreenshotImages.webp()).format()).isEqualTo(ScreenshotFormat.WEBP);
        assertThat(ScreenshotImages.image(ScreenshotImages.bmp()).format()).isEqualTo(ScreenshotFormat.BMP);
    }

    @Test
    void keepsTheBytesAsUploaded() throws IOException {
        try (InputStream content =
                ScreenshotImages.image(ScreenshotImages.gif()).content().open()) {
            assertThat(content.readAllBytes()).isEqualTo(ScreenshotImages.gif());
        }
    }

    @Test
    void refusesWhatIsNoPictureOfTheFormats() {
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.text()))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("screenshot.format-unsupported");
                    assertThat(e.field()).isEqualTo("files");
                });
        assertThatThrownBy(() -> ScreenshotImages.image(new byte[0]))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
    }

    @Test
    void takesAPictureOfTenMegabytesAndNoMore() {
        assertThat(ScreenshotImages.image(ScreenshotImages.pngOf(ScreenshotImage.MAX_BYTES))
                        .format())
                .isEqualTo(ScreenshotFormat.PNG);
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.pngOf(ScreenshotImage.MAX_BYTES + 1)))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("screenshot.too-large");
                    assertThat(e.field()).isEqualTo("files");
                });
    }

    @Test
    void judgesThePictureByItsFirstBytesAndItsSizeWithoutReadingIt() {
        ScreenshotContent unread = () -> {
            throw new AssertionError("the content is read");
        };

        assertThat(ScreenshotImage.of(ScreenshotImages.png(), ScreenshotImage.MAX_BYTES, NAME, unread)
                        .format())
                .isEqualTo(ScreenshotFormat.PNG);
        assertThatThrownBy(
                        () -> ScreenshotImage.of(ScreenshotImages.png(), ScreenshotImage.MAX_BYTES + 1L, NAME, unread))
                .isInstanceOf(ScreenshotTooLargeException.class);
    }

    @Test
    void tellsANativeScreenshotByTheExtensionOfItsFile() {
        assertThat(ScreenshotImages.image(ScreenshotImages.vectorScreen(), "elite.vscr")
                        .format())
                .isEqualTo(ScreenshotFormat.VECTOR_SCREEN);
        assertThat(ScreenshotImages.image(ScreenshotImages.bkScreen(), "monty.bkscr")
                        .format())
                .isEqualTo(ScreenshotFormat.BK_SCREEN);
        assertThat(ScreenshotImages.image(ScreenshotImages.agatScreen(7, 0x03, 0, 8192), "robbo.agscr")
                        .format())
                .isEqualTo(ScreenshotFormat.AGAT_SCREEN);
        assertThat(ScreenshotImages.image(ScreenshotImages.vectorScreen(), "ELITE.VSCR")
                        .format())
                .isEqualTo(ScreenshotFormat.VECTOR_SCREEN);
    }

    @Test
    void refusesANativeScreenshotOfAnotherSize() {
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.bkScreen(), "elite.vscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.vectorScreen(), "monty.bkscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.png(), "elite.vscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
    }

    @Test
    void takesTheMemoryOfTheAgatThatItsVideoModeShows() {
        int[][] shown = {
            // Agat-7: low, middle and high resolution graphics, text of 32 and of 64 columns
            {7, 0x00, 0, 2048},
            {7, 0x01, 0, 8192},
            {7, 0x03, 0, 8192},
            {7, 0x02, 0, 2048},
            {7, 0x82, 0, 2048},
            // Agat-9: colour graphics of high and middle resolution, text, mono graphics of 256 and 512 points
            {9, 0x00, 0, 16384},
            {9, 0x01, 0, 8192},
            {9, 0x02, 0, 2048},
            {9, 0x82, 0, 2048},
            {9, 0x03, 0, 8192},
            {9, 0x83, 0, 16384},
            // Agat-9 in the Apple II mode: its text page and its graphics page
            {9, 0x00, 1, 1024 + 8192},
        };
        for (int[] screen : shown) {
            assertThat(ScreenshotImages.image(
                                    ScreenshotImages.agatScreen(screen[0], screen[1], screen[2], screen[3]),
                                    "shot.agscr")
                            .format())
                    .as("model %d, mode %02x, Apple II %d", screen[0], screen[1], screen[2])
                    .isEqualTo(ScreenshotFormat.AGAT_SCREEN);
        }
    }

    @Test
    void refusesAnAgatScreenshotWhoseMemoryIsNotWhatItsModeShows() {
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.agatScreen(7, 0x03, 0, 2048), "shot.agscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.agatScreen(9, 0x00, 0, 8192), "shot.agscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        // The Agat-7 has no Apple II mode, and no machine is numbered 8
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.agatScreen(7, 0x00, 1, 9216), "shot.agscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.agatScreen(8, 0x03, 0, 8192), "shot.agscr"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
    }
}
