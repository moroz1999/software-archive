package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** An import an entry came from: the source archive, the id there and its page there. */
@Schema(name = "Origin")
public record PublicOriginDto(
        String origin, String externalId, @Nullable String url) {}
