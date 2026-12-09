package com.archive.backend.publicapi.read;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The tree of categories for the public API. */
public interface PublicCategoryReadRepository {

    List<CategoryNode> findTree();

    Optional<CategoryEntry> findCategory(UUID id);
}
