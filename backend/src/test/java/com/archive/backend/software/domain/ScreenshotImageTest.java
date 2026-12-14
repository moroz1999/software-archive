package com.archive.backend.software.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.shared.domain.error.RuleViolationException;
import com.archive.backend.shared.domain.file.FileContent;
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
        FileContent unread = () -> {
            throw new AssertionError("the content is read");
        };

        assertThat(ScreenshotImage.of(ScreenshotImages.png(), ScreenshotImage.MAX_BYTES, NAME, unread)
                        .format())
                .isEqualTo(ScreenshotFormat.PNG);
        assertThatThrownBy(
                        () -> ScreenshotImage.of(ScreenshotImages.png(), ScreenshotImage.MAX_BYTES + 1L, NAME, unread))
                .isInstanceOf(ScreenshotTooLargeException.class);
    }

    /** Every native format, one for each video mode of a machine, by its extension and its size. */
    private static final Object[][] NATIVE = {
        {"v6c", 32786, ScreenshotFormat.VECTOR_256},
        {"v6h", 32786, ScreenshotFormat.VECTOR_512},
        {"bkm", 16386, ScreenshotFormat.BK_MONO},
        {"bkc", 16386, ScreenshotFormat.BK0010_COLOUR},
        {"bk11", 16387, ScreenshotFormat.BK0011_COLOUR},
        {"a7l", 2048, ScreenshotFormat.AGAT7_LOW},
        {"a7m", 8192, ScreenshotFormat.AGAT7_MIDDLE},
        {"a7h", 8192, ScreenshotFormat.AGAT7_HIGH},
        {"a7t", 2048, ScreenshotFormat.AGAT7_TEXT32},
        {"a7w", 2049, ScreenshotFormat.AGAT7_TEXT64},
        {"a9c", 16385, ScreenshotFormat.AGAT9_COLOUR},
        {"a9m", 8192, ScreenshotFormat.AGAT9_MIDDLE},
        {"a9h", 8193, ScreenshotFormat.AGAT9_MONO},
        {"a9d", 16385, ScreenshotFormat.AGAT9_DOUBLE},
        {"a9t", 2048, ScreenshotFormat.AGAT9_TEXT32},
        {"a9w", 2049, ScreenshotFormat.AGAT9_TEXT64},
        {"a2t", 1025, ScreenshotFormat.APPLE_TEXT},
        {"a2h", 8192, ScreenshotFormat.APPLE_GRAPHICS},
        {"a2x", 9217, ScreenshotFormat.APPLE_MIXED},
    };

    @Test
    void tellsANativeScreenshotByTheExtensionOfItsFile() {
        for (Object[] format : NATIVE) {
            assertThatNoException()
                    .as("shot.%s of %d bytes", format[0], format[1])
                    .isThrownBy(() -> ScreenshotImages.image(new byte[(int) format[1]], "shot." + format[0]));
            assertThat(ScreenshotImages.image(new byte[(int) format[1]], "shot." + format[0])
                            .format())
                    .as("shot.%s", format[0])
                    .isEqualTo(format[2]);
        }
        assertThat(ScreenshotImages.image(new byte[32786], "ELITE.V6C").format())
                .isEqualTo(ScreenshotFormat.VECTOR_256);
    }

    @Test
    void refusesANativeScreenshotOfAnotherSize() {
        for (Object[] format : NATIVE) {
            int size = (int) format[1];
            assertThatThrownBy(() -> ScreenshotImages.image(new byte[size - 1], "shot." + format[0]))
                    .as("shot.%s of %d bytes", format[0], size - 1)
                    .isInstanceOf(ScreenshotFormatUnsupportedException.class);
            assertThatThrownBy(() -> ScreenshotImages.image(new byte[size + 1], "shot." + format[0]))
                    .as("shot.%s of %d bytes", format[0], size + 1)
                    .isInstanceOf(ScreenshotFormatUnsupportedException.class);
        }
        assertThatThrownBy(() -> ScreenshotImages.image(ScreenshotImages.png(), "elite.v6c"))
                .isInstanceOf(ScreenshotFormatUnsupportedException.class);
    }
}
