package com.archive.backend.event.read;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An event of the catalog with its dates as recorded and its primary place. */
public record EventCatalogItem(
        UUID id,
        String title,
        String kind,
        @Nullable String format,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year,
        @Nullable EventPlace place) {}
