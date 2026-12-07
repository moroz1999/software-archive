package com.archive.backend.software.read;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * A screenshot of software or of a release, its picture served under its format and its id (docs/features/screenshots.md).
 *
 * @param format the code of its format: of a picture, or of a native screenshot of a machine
 */
public record SoftwareScreenshot(UUID id, String format) {

    /** Where its picture to show is served: told by its address alone, without the database. */
    public String url() {
        return "/api/screenshots/" + format + "/" + id;
    }

    /** The screenshots of an SQL array of their keys, {@code format/id} each ({@link CardScreenshotsSql#key}). */
    public static List<SoftwareScreenshot> ofKeys(String[] keys) {
        return Arrays.stream(keys)
                .map(key -> {
                    int slash = key.indexOf('/');
                    return new SoftwareScreenshot(UUID.fromString(key.substring(slash + 1)), key.substring(0, slash));
                })
                .toList();
    }
}
