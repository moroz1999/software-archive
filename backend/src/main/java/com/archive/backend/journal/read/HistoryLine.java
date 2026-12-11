package com.archive.backend.journal.read;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** An action in the history of an entry, as anybody reads it: when, who and what, never with what. */
public record HistoryLine(Instant at, @Nullable String user, String action) {}
