package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.publicapi.domain.PublicPage;
import com.archive.backend.software.domain.SoftwareId;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A page of all releases, only of the software or of the platform when one is given. */
public record ListPublicReleasesQuery(
        @Nullable SoftwareId software,
        @Nullable Platform platform,
        @Nullable Instant modifiedSince,
        PublicPage page) {}
