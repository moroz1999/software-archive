package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One category with its parent, none at the top of the tree, and its subcategories in order. */
@Schema(name = "Category")
public record PublicCategoryDto(
        UUID id,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names,

        @Nullable UUID parentId,
        List<PublicCategoryReferenceDto> children,
        Instant modifiedAt) {}
