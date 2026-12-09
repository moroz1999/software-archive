package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A country with its ISO code, if known, and its names in every language. */
@Schema(name = "Country")
public record PublicCountryDto(
        UUID id,
        @Nullable String code,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names) {}
