package com.archive.backend.software.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.shared.domain.error.RuleViolationException;
import com.archive.backend.shared.domain.file.FileContent;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

/**
 * A manual is a text, a PDF, a Word or RTF document, a DjVu or an archive of them, of at most 100 MB
 * (docs/domain/software.md#manuals).
 */
class ManualUploadTest {

    @Test
    void tellsTheFormatByTheContentWhateverTheName() {
        assertThat(TestManuals.upload(TestManuals.pdf(), "manual.bin").format()).isEqualTo(ManualFormat.PDF);
        assertThat(TestManuals.upload(TestManuals.djvu(), "manual.djv").format())
                .isEqualTo(ManualFormat.DJVU);
        assertThat(TestManuals.upload(TestManuals.doc(), "MANUAL.DOC").format()).isEqualTo(ManualFormat.DOC);
        assertThat(TestManuals.upload(TestManuals.rtf(), "manual.txt").format()).isEqualTo(ManualFormat.RTF);
        assertThat(TestManuals.upload(TestManuals.zip(), "manual").format()).isEqualTo(ManualFormat.ZIP);
        assertThat(TestManuals.upload(TestManuals.rar(), "manual.rar").format()).isEqualTo(ManualFormat.RAR);
        assertThat(TestManuals.upload(TestManuals.sevenZip(), "manual.7z").format())
                .isEqualTo(ManualFormat.SEVEN_ZIP);
    }

    @Test
    void takesAZipNamedAsAWordDocumentForOne() {
        assertThat(TestManuals.upload(TestManuals.zip(), "manual.docx").format())
                .isEqualTo(ManualFormat.DOCX);
        assertThat(TestManuals.upload(TestManuals.zip(), "MANUAL.DOCX").format())
                .isEqualTo(ManualFormat.DOCX);
        assertThatThrownBy(() -> TestManuals.upload(TestManuals.text(), "manual.docx"))
                .isInstanceOf(ManualFormatUnsupportedException.class);
    }

    @Test
    void takesAFileWithoutASignatureAsATextByItsExtension() {
        assertThat(TestManuals.upload(TestManuals.text(), "readme.txt").format())
                .isEqualTo(ManualFormat.TXT);
        assertThat(TestManuals.upload(TestManuals.text(), "README.TXT").format())
                .isEqualTo(ManualFormat.TXT);
        assertThat(TestManuals.upload(new byte[0], "empty.txt").format()).isEqualTo(ManualFormat.TXT);
    }

    @Test
    void refusesWhatIsNoManualOfTheFormats() {
        assertThatThrownBy(() -> TestManuals.upload(TestManuals.text(), "readme.nfo"))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("manual.format-unsupported");
                    assertThat(e.field()).isEqualTo("files");
                });
        assertThatThrownBy(() -> TestManuals.upload(ScreenshotImages.png(), "cover.png"))
                .isInstanceOf(ManualFormatUnsupportedException.class);
        // A picture named as a text is a picture still.
        assertThatThrownBy(() -> TestManuals.upload(ScreenshotImages.png(), "readme.txt"))
                .isInstanceOf(ManualFormatUnsupportedException.class);
    }

    @Test
    void takesAManualOfAHundredMegabytesAndNoMore() {
        FileContent unread = () -> {
            throw new AssertionError("the content is read");
        };

        assertThat(ManualUpload.of(TestManuals.pdf(), ManualUpload.MAX_BYTES, new ManualFileName("m.pdf"), unread)
                        .size())
                .isEqualTo(100L * 1024 * 1024);
        assertThatThrownBy(() -> ManualUpload.of(
                        TestManuals.pdf(), ManualUpload.MAX_BYTES + 1, new ManualFileName("m.pdf"), unread))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("manual.too-large");
                    assertThat(e.field()).isEqualTo("files");
                });
    }

    @Test
    void keepsTheNameAndTheBytesAsUploaded() throws IOException {
        ManualUpload upload = TestManuals.upload(TestManuals.pdf(), "Elite — руководство.pdf");

        assertThat(upload.name()).isEqualTo(new ManualFileName("Elite — руководство.pdf"));
        assertThat(upload.size()).isEqualTo(TestManuals.pdf().length);
        try (InputStream content = upload.content().open()) {
            assertThat(content.readAllBytes()).isEqualTo(TestManuals.pdf());
        }
    }
}
