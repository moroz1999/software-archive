package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.publicapi.domain.PublicPage;
import com.archive.backend.software.domain.SoftwareId;
import org.jspecify.annotations.Nullable;

/** A page of all releases, only of the software or of the platform when one is given. */
public record ListPublicReleasesQuery(
        @Nullable SoftwareId software, @Nullable PlatformCode platform, PublicPage page) {}
