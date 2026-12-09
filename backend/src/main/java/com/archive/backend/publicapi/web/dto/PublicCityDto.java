package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import java.util.UUID;

/** A city with its names in every language. */
@Schema(name = "City")
public record PublicCityDto(
        UUID id,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names) {}
