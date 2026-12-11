package com.archive.backend.software.app;

import com.archive.backend.software.domain.ScreenshotId;

/** The picture to show of a screenshot, asked by its id alone. */
public record GetShownScreenshotQuery(ScreenshotId id) {}
