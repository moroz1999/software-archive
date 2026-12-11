package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.domain.PublicPage;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A page of all events. */
public record ListPublicEventsQuery(@Nullable Instant modifiedSince, PublicPage page) {}
