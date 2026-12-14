package com.archive.backend.software.infra;

import com.archive.backend.shared.infra.TransactionalFileFolder;
import com.archive.backend.software.domain.ScreenshotFormat;
import com.archive.backend.software.domain.ScreenshotId;
import com.archive.backend.software.domain.ScreenshotImage;
import com.archive.backend.software.domain.ScreenshotPictureRepository;
import com.archive.backend.software.read.ScreenshotFile;
import com.archive.backend.software.read.ScreenshotFileSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The pictures of screenshots as files in the storage folder, each named by its screenshot. The files follow the
 * change that keeps the screenshots: a picture stored by a change that rolls back is deleted, and a discarded one is
 * deleted only once its change commits (docs/features/screenshots.md#storage).
 */
@Repository
public class FileSystemScreenshotFiles implements ScreenshotPictureRepository, ScreenshotFileSource {

    /** The type of the drawing of a native screenshot. */
    private static final String DRAWING = "image/webp";

    private final TransactionalFileFolder folder;
    private final JdbcClient jdbc;
    private final ScreenshotRenders renders;

    public FileSystemScreenshotFiles(
            ScreenshotStorageProperties properties, JdbcClient jdbc, ScreenshotRenders renders) {
        this.folder = new TransactionalFileFolder(properties.folder());
        this.jdbc = jdbc;
        this.renders = renders;
    }

    @Override
    public void store(ScreenshotId id, ScreenshotImage image) {
        folder.store(id.value(), image.content());
    }

    @Override
    public void discard(List<ScreenshotId> ids) {
        folder.discard(ids.stream().map(ScreenshotId::value).toList());
    }

    @Override
    public Optional<ScreenshotFile> find(UUID screenshotId) {
        return format(screenshotId)
                .map(format -> new ScreenshotFile(file(screenshotId), mediaType(ScreenshotFormat.fromCode(format))))
                .filter(found -> Files.isRegularFile(found.path()));
    }

    @Override
    public Optional<ScreenshotFile> shown(UUID screenshotId) {
        return format(screenshotId).flatMap(format -> picture(format, screenshotId));
    }

    private Optional<String> format(UUID screenshotId) {
        return jdbc.sql("""
                        SELECT format FROM software_screenshot WHERE id = :id
                        UNION ALL
                        SELECT format FROM software_release_screenshot WHERE id = :id
                        """).param("id", screenshotId).query(String.class).optional();
    }

    /**
     * Told by the format of the address alone: the database is not asked. A native screenshot is drawn once and served
     * as its drawing from then on; a file of another size than its format has is none of it.
     */
    @Override
    public Optional<ScreenshotFile> picture(String format, UUID screenshotId) {
        ScreenshotFormat shown = ScreenshotFormat.fromCode(format);
        if (!shown.isNative()) {
            Path file = file(screenshotId);
            return Files.isRegularFile(file)
                    ? Optional.of(new ScreenshotFile(file, mediaType(shown)))
                    : Optional.empty();
        }
        Path drawing = renders.of(format, screenshotId);
        if (Files.isRegularFile(drawing)) {
            return Optional.of(new ScreenshotFile(drawing, DRAWING));
        }
        Path dump = file(screenshotId);
        try {
            if (!Files.isRegularFile(dump) || !shown.fitsNative(Files.size(dump))) {
                return Optional.empty();
            }
            return Optional.of(
                    new ScreenshotFile(renders.drawing(shown, screenshotId, Files.readAllBytes(dump)), DRAWING));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read native screenshot " + screenshotId, e);
        }
    }

    private Path file(UUID screenshotId) {
        return folder.file(screenshotId);
    }

    /** A native screenshot is bytes of a machine, which a browser cannot show as a picture. */
    private static String mediaType(ScreenshotFormat format) {
        return format.isNative() ? "application/octet-stream" : "image/" + format.code();
    }
}
