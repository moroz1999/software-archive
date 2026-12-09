package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** Another title of software, in its language if known. */
@Schema(name = "AlternativeTitle")
public record PublicAlternativeTitleDto(
        String title, @Nullable String language) {}
