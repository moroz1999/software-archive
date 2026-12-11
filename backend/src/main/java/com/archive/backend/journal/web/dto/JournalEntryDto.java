package com.archive.backend.journal.web.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An action of the journal as administrators read it. */
public record JournalEntryDto(
        Instant at,
        @Nullable String user,
        @Schema(ref = "JournalAction") String action,
        EntryDto subject,
        @Nullable EntryDto target,

        @JsonRawValue @Schema(types = "object", description = "The command the action was done with")
        String parameters) {

    /** An entry named by an action: no title once it is deleted. */
    public record EntryDto(
            @Schema(ref = "JournalEntryType") String type,
            UUID id,
            @Nullable String title) {}
}
