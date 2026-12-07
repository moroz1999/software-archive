package com.archive.backend.software.infra;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Where the pictures of screenshots are kept.
 *
 * @param storagePath the folder of the pictures, outside any container: they are kept as the database is
 * @param renderPath the folder of the drawings of native screenshots, a cache served as they are
 */
@ConfigurationProperties("screenshots")
public record ScreenshotStorageProperties(
        String storagePath,
        @DefaultValue("../upload/renders") String renderPath) {

    /**
     * The folder in the file system, relative ones from the working folder. Bound as text: Spring would read a path
     * as a resource of the class path, where a folder above the working one has no meaning.
     */
    public Path folder() {
        return Path.of(storagePath).toAbsolutePath().normalize();
    }

    /** The folder of the drawings in the file system, read as the folder of the pictures is. */
    public Path renders() {
        return Path.of(renderPath).toAbsolutePath().normalize();
    }
}
