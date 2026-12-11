package com.archive.backend.journal.read;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * An action as administrators read it: when, who (nobody once the account is deleted), what, to which entry, to which
 * other entry, and the command it was done with as JSON.
 */
public record JournalLine(
        Instant at,
        @Nullable String user,
        String action,
        JournaledEntry subject,
        @Nullable JournaledEntry target,
        String parameters) {}
