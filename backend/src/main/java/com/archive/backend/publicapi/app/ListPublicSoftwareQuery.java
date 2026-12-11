package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.publicapi.domain.PublicPage;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A page of all software, only of the platform when one is given. */
public record ListPublicSoftwareQuery(
        @Nullable Platform platform, @Nullable Instant modifiedSince, PublicPage page) {}
