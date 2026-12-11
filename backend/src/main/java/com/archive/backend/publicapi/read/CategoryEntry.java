package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One category: its titles in every language, its parent, none at the top of the tree, its subcategories in order. */
public record CategoryEntry(
        UUID id,
        Map<String, String> names,
        @Nullable UUID parentId,
        List<CategoryReference> children,
        Instant modifiedAt) {}
