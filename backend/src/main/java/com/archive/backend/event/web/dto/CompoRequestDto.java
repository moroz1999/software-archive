package com.archive.backend.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** Body of adding and of editing a compo. */
public record CompoRequestDto(
        @Nullable String title,
        @Schema(ref = "CompoType") @Nullable String type,
        @Nullable String resultsUrl) {}
