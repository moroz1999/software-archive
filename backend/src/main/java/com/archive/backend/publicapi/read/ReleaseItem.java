package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A release in a list: its software, its own title if it has one, its version, type and release date. */
public record ReleaseItem(
        UUID id,
        UUID softwareId,
        @Nullable String title,
        @Nullable String version,
        String type,
        @Nullable String releaseDate,
        Instant addedAt,
        Instant modifiedAt) {}
