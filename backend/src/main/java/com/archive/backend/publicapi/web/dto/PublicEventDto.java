package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about an event. */
@Schema(name = "Event")
public record PublicEventDto(
        UUID id,
        String title,
        @Schema(ref = "EventKind") String kind,
        @Schema(ref = "EventFormat") @Nullable String format,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,

        @Schema(description = "The year of an event whose days are not known") @Nullable
        Integer year,

        @Nullable String description,
        @Nullable String website,
        List<PublicLocationDto> locations,
        List<PublicCompoDto> compos,
        Instant modifiedAt) {}
