package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a label. */
@Schema(name = "Label")
public record PublicLabelDto(
        UUID id,
        String name,

        @Schema(description = "None while nobody knows whose it is") @Nullable
        PublicLabelOwnerDto owner,

        @Schema(description = "Whether its person is shown by it")
        boolean displayName,

        @Schema(description = "The groups it was a member of")
        List<PublicReferenceDto> groups,

        List<PublicLocationDto> locations,
        List<PublicOriginDto> origins,
        Instant addedAt,
        Instant modifiedAt) {}
