package com.archive.backend.publicapi.app;

import com.archive.backend.software.domain.SoftwareId;

/** One software for an outside reader. */
public record GetPublicSoftwareQuery(SoftwareId id) {}
