package com.archive.backend.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Body of adding and of editing an event; the locations are its whole list. */
public record EventRequestDto(
        @Nullable String title,
        @Schema(ref = "EventKind") @Nullable String kind,
        @Schema(ref = "EventFormat") @Nullable String format,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year,
        @Nullable String description,
        @Nullable String website,
        @Nullable List<LocationDto> locations) {

    public record LocationDto(
            @Nullable UUID country,
            @Nullable UUID city,
            @Nullable Boolean primary) {}
}
