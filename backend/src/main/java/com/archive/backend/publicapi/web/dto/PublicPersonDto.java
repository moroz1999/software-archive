package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a person. */
@Schema(name = "Person")
public record PublicPersonDto(
        UUID id,
        String name,
        @Nullable String realName,
        @Nullable String notes,
        List<PublicPersonLabelDto> labels,
        List<PublicReferenceDto> groups,
        List<PublicLocationDto> locations,
        List<PublicOriginDto> origins,
        Instant addedAt,
        Instant modifiedAt) {}
