package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about an event: where and when it took place, its compos and their results. */
public record EventEntry(
        UUID id,
        String title,
        String kind,
        @Nullable String format,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year,
        @Nullable String description,
        @Nullable String website,
        List<Location> locations,
        List<Compo> compos,
        Instant modifiedAt) {

    public record Compo(
            UUID id,
            String title,
            @Nullable String type,
            @Nullable String resultsUrl,
            List<CompoEntry> entries) {}

    /** A work in a compo with its place, none for an unplaced one. */
    public record CompoEntry(
            UUID id, @Nullable Integer place, @Nullable String notes, SoftwareReference software) {}
}
