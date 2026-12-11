package com.archive.backend.software.app;

import com.archive.backend.software.domain.ScreenshotNotFoundException;
import com.archive.backend.software.read.ScreenshotFile;
import com.archive.backend.software.read.ScreenshotFileSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The picture to show of a screenshot, in the format it is stored in: a picture as stored, a native screenshot drawn
 * (docs/features/screenshots.md#native-screenshots).
 */
@Service
@RequiredArgsConstructor
public class GetShownScreenshotHandler {

    private final ScreenshotFileSource files;

    @Transactional(readOnly = true)
    public ScreenshotFile handle(GetShownScreenshotQuery q) {
        return files.shown(q.id().value()).orElseThrow(ScreenshotNotFoundException::new);
    }
}
