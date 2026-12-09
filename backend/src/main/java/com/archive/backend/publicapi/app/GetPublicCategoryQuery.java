package com.archive.backend.publicapi.app;

import com.archive.backend.category.domain.CategoryId;

/** One category for an outside reader. */
public record GetPublicCategoryQuery(CategoryId id) {}
