package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a group. */
@Schema(name = "Group")
public record PublicGroupDto(
        UUID id,
        String name,
        @Nullable String notes,
        List<String> types,
        @Schema(description = "Its alternative names") List<PublicReferenceDto> labels,
        List<PublicGroupMemberDto> members,

        @Schema(description = "The groups that are members of it")
        List<PublicReferenceDto> memberGroups,

        @Schema(description = "The groups it is a member of")
        List<PublicReferenceDto> groups,

        List<PublicLocationDto> locations,
        List<PublicOriginDto> origins,
        Instant addedAt,
        Instant modifiedAt) {}
