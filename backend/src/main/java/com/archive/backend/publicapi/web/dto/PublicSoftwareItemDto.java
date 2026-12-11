package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Software in the list of all software. */
@Schema(name = "SoftwareItem")
public record PublicSoftwareItemDto(
        UUID id,
        String title,
        @Schema(ref = "Platform") String platform,

        @Schema(description = "As written: a year (1987) or a day (1987-05-03)") @Nullable
        String releaseDate,

        Instant addedAt,
        Instant modifiedAt) {}
