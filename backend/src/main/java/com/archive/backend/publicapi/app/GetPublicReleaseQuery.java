package com.archive.backend.publicapi.app;

import com.archive.backend.software.domain.ReleaseId;

/** One release for an outside reader. */
public record GetPublicReleaseQuery(ReleaseId id) {}
