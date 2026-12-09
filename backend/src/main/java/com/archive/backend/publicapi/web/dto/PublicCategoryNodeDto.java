package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A category of the tree with its subcategories, in their order. */
@Schema(name = "CategoryNode")
public record PublicCategoryNodeDto(
        UUID id,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names,

        List<PublicCategoryNodeDto> children) {}
