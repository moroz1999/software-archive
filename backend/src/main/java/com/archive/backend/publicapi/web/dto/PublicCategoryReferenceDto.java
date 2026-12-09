package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import java.util.UUID;

/** A category with its titles in every language. */
@Schema(name = "CategoryReference")
public record PublicCategoryReferenceDto(
        UUID id,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names) {}
