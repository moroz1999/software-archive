package com.archive.backend.event.read;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The header of an event page; whether the reader may change the event and its compos. */
public record EventDetails(
        UUID id,
        String title,
        String kind,
        @Nullable String format,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year,
        @Nullable String description,
        @Nullable String website,
        List<EventLocation> locations,
        boolean canChange) {}
