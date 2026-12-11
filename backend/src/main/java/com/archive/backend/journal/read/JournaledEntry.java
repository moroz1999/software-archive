package com.archive.backend.journal.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An entry named in the journal: its kind, its id and its name now; no name once it is deleted. */
public record JournaledEntry(String type, UUID id, @Nullable String title) {}
