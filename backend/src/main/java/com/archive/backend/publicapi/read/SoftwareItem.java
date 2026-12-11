package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Software in its list: its title, the code of its platform, its release date as written and when it was added. */
public record SoftwareItem(
        UUID id, String title, String platform, @Nullable String releaseDate, Instant addedAt, Instant modifiedAt) {}
