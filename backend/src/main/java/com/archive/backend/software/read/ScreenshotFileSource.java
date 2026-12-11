package com.archive.backend.software.read;

import java.util.Optional;
import java.util.UUID;

/** Finds the stored picture of a screenshot; empty when there is no such screenshot. */
public interface ScreenshotFileSource {

    Optional<ScreenshotFile> find(UUID screenshotId);

    /**
     * The picture to show of the screenshot stored under the id in the format of the code, told by its address alone:
     * a picture as stored, a native screenshot drawn; empty when there is no such file.
     */
    Optional<ScreenshotFile> picture(String format, UUID screenshotId);

    /** The picture to show of the screenshot, in the format it is stored in; empty when there is no such screenshot. */
    Optional<ScreenshotFile> shown(UUID screenshotId);
}
