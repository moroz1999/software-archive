package com.archive.backend.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record EventCatalogItemDto(
        UUID id,
        String title,
        @Schema(ref = "EventKind") String kind,
        @Schema(ref = "EventFormat") @Nullable String format,
        @Nullable String startDate,
        @Nullable String endDate,
        @Nullable Integer year,
        @Nullable PlaceDto place) {

    public record PlaceDto(
            @Nullable UUID countryId,
            @Nullable String country,
            @Nullable UUID cityId,
            @Nullable String city) {}
}
