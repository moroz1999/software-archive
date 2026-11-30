package com.archive.backend.event.web.dto;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The compos of one event a work entered. */
public record SoftwareCompoEntriesDto(EventDto event, List<EntryDto> entries) {

    public record EventDto(
            UUID id,
            String title,
            @Nullable String startDate,
            @Nullable String endDate,
            @Nullable Integer year) {}

    public record EntryDto(
            UUID id,
            CompoDto compo,
            @Nullable Integer place,
            @Nullable String notes) {}

    public record CompoDto(UUID id, String title) {}
}
