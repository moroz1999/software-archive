package com.archive.backend.software.app;

import com.archive.backend.software.domain.ScreenshotNotFoundException;
import com.archive.backend.software.read.ScreenshotFile;
import com.archive.backend.software.read.ScreenshotFileSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The picture to show of a screenshot, found by the format in its address without asking the database: a picture as
 * stored, a native screenshot drawn (docs/features/screenshots.md#native-screenshots).
 */
@Service
@RequiredArgsConstructor
public class GetScreenshotPictureHandler {

    private final ScreenshotFileSource files;

    @Transactional(readOnly = true)
    public ScreenshotFile handle(GetScreenshotPictureQuery q) {
        return files.picture(q.format().code(), q.id().value()).orElseThrow(ScreenshotNotFoundException::new);
    }
}
