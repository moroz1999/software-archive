package com.archive.backend.software.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A screenshot, the address of its picture and its format, which tells how to show it. */
public record ScreenshotDto(
        UUID id,
        String url,
        @Schema(ref = "ScreenshotFormat") String format) {}
