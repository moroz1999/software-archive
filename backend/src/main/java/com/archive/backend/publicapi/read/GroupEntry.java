package com.archive.backend.publicapi.read;

import com.archive.backend.shared.read.ExternalOrigin;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Everything the archive knows about a group: its types, its alternative names, its members, the groups it holds and
 * the groups it is a member of.
 */
public record GroupEntry(
        UUID id,
        String name,
        @Nullable String notes,
        List<String> types,
        List<Reference> labels,
        List<Member> members,
        List<Reference> memberGroups,
        List<Reference> groups,
        List<Location> locations,
        List<ExternalOrigin> origins,
        Instant addedAt,
        Instant modifiedAt) {

    /** A member: a person, or a label with the person it belongs to once that is found out. */
    public record Member(
            @Nullable Reference person, @Nullable Reference label, List<String> roles) {}
}
