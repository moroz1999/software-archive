package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.publicapi.domain.PublicPage;
import org.jspecify.annotations.Nullable;

/** A page of all software, only of the platform when one is given. */
public record ListPublicSoftwareQuery(@Nullable PlatformCode platform, PublicPage page) {}
