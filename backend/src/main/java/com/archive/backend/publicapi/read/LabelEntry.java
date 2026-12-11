package com.archive.backend.publicapi.read;

import com.archive.backend.shared.read.ExternalOrigin;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a label: its owner once it is found out, and the groups it was a member of. */
public record LabelEntry(
        UUID id,
        String name,
        @Nullable Owner owner,
        boolean displayName,
        List<Reference> groups,
        List<Location> locations,
        List<ExternalOrigin> origins,
        Instant addedAt,
        Instant modifiedAt) {

    /** The {@code person} or the {@code group} the label belongs to, under its main name. */
    public record Owner(String type, UUID id, String name) {}
}
