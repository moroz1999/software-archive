package com.archive.backend.journal.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** An action in the history of an entry: when, who (nobody once the account is deleted) and what. */
public record HistoryLineDto(
        Instant at,
        @Nullable String user,
        @Schema(ref = "JournalAction") String action) {}
