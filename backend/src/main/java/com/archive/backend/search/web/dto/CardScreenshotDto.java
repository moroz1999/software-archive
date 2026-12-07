package com.archive.backend.search.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A screenshot a card shows, with where its picture is served and its format, which tells how to show it. */
public record CardScreenshotDto(
        UUID id,
        String url,
        @Schema(ref = "ScreenshotFormat") String format) {}
