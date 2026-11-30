package com.archive.backend.event.web.dto;

import com.archive.backend.software.web.dto.SoftwareListItemDto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A compo of an event with every entry, its work as a card of the archive's lists. */
public record CompoResultsDto(
        UUID id,
        String title,
        @Schema(ref = "CompoType") @Nullable String type,
        List<EntryDto> entries) {

    public record EntryDto(
            UUID id, @Nullable Integer place, @Nullable String notes, SoftwareListItemDto software) {}
}
