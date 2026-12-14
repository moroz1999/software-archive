package com.archive.backend.software.infra;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Puts the fixture screenshots, release archives and manuals into their storage folders; a file already there is left
 * as it is (docs/testing.md#fixtures).
 */
@Component
@Profile("fixtures")
public class FixtureUploads {

    private final Path screenshotRoot;
    private final Path archiveRoot;
    private final Path manualRoot;

    public FixtureUploads(
            ScreenshotStorageProperties screenshotProperties,
            ReleaseArchiveStorageProperties archiveProperties,
            ManualStorageProperties manualProperties) {
        this.screenshotRoot = screenshotProperties.folder();
        this.archiveRoot = archiveProperties.folder();
        this.manualRoot = manualProperties.folder();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void copy() throws IOException {
        // A fixture picture carries its type in its name, so that it can be looked at; the stored one is its id alone.
        Files.createDirectories(screenshotRoot);
        for (Resource picture : resources("screenshots/*.*")) {
            String name = Objects.requireNonNull(picture.getFilename());
            copy(picture, screenshotRoot.resolve(name.substring(0, name.lastIndexOf('.'))));
        }
        copyAll("release-archives/*", archiveRoot);
        copyAll("manuals/*", manualRoot);
    }

    private static void copyAll(String pattern, Path root) throws IOException {
        Files.createDirectories(root);
        for (Resource file : resources(pattern)) {
            copy(file, root.resolve(Objects.requireNonNull(file.getFilename())));
        }
    }

    private static Resource[] resources(String pattern) throws IOException {
        return new PathMatchingResourcePatternResolver().getResources("classpath:db/fixtures/" + pattern);
    }

    private static void copy(Resource source, Path target) {
        if (Files.notExists(target)) {
            try (InputStream in = source.getInputStream()) {
                Files.copy(in, target);
            } catch (IOException e) {
                throw new UncheckedIOException("Could not copy the fixture file " + source.getFilename(), e);
            }
        }
    }
}
