package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An event in its list: its title, kind and dates, or the year of one whose days are not known. */
public record EventItem(
        UUID id,
        String title,
        String kind,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year,
        Instant modifiedAt) {}
