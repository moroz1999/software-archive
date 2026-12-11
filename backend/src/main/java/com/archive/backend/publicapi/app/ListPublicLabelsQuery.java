package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.domain.PublicPage;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A page of all labels. */
public record ListPublicLabelsQuery(@Nullable Instant modifiedSince, PublicPage page) {}
