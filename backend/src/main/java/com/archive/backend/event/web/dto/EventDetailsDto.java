package com.archive.backend.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record EventDetailsDto(
        UUID id,
        String title,
        @Schema(ref = "EventKind") String kind,
        @Schema(ref = "EventFormat") @Nullable String format,
        @Nullable String startDate,
        @Nullable String endDate,
        @Nullable Integer year,
        @Nullable String description,
        @Nullable String website,
        List<LocationDto> locations,
        boolean canChange) {

    public record LocationDto(
            @Nullable UUID countryId,
            @Nullable String country,
            @Nullable UUID cityId,
            @Nullable String city,
            boolean primary) {}
}
