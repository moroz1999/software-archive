package com.archive.backend.software.app;

import com.archive.backend.software.domain.ScreenshotFormat;
import com.archive.backend.software.domain.ScreenshotId;

/** The picture to show of a screenshot, asked by the format its address names. */
public record GetScreenshotPictureQuery(ScreenshotFormat format, ScreenshotId id) {}
