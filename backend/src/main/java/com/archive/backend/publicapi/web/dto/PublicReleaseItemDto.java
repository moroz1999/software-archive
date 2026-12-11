package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A release in a list. */
@Schema(name = "ReleaseItem")
public record PublicReleaseItemDto(
        UUID id,
        UUID softwareId,

        @Schema(description = "Its own title; none when it goes under the title of its software") @Nullable
        String title,

        @Nullable String version,
        @Schema(ref = "ReleaseType") String type,

        @Schema(description = "As written: a year (1987) or a day (1987-05-03)") @Nullable
        String releaseDate,

        Instant addedAt,
        Instant modifiedAt) {}
