package com.archive.backend.publicapi.read;

import com.archive.backend.shared.read.ExternalOrigin;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a person: their labels, their groups, where they live. */
public record PersonEntry(
        UUID id,
        String name,
        @Nullable String realName,
        @Nullable String notes,
        List<PersonLabel> labels,
        List<Reference> groups,
        List<Location> locations,
        List<ExternalOrigin> origins,
        Instant addedAt,
        Instant modifiedAt) {

    public record PersonLabel(UUID id, String name, boolean displayName) {}
}
