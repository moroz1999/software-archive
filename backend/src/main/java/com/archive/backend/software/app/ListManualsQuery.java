package com.archive.backend.software.app;

import com.archive.backend.software.domain.SoftwareId;

/** The manuals of the software, in their order. */
public record ListManualsQuery(SoftwareId softwareId) {}
