package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An event in its list. */
@Schema(name = "EventItem")
public record PublicEventItemDto(
        UUID id,
        String title,
        @Schema(ref = "EventKind") String kind,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,

        @Schema(description = "The year of an event whose days are not known") @Nullable
        Integer year,

        Instant modifiedAt) {}
