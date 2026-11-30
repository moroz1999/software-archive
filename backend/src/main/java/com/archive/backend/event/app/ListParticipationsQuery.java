package com.archive.backend.event.app;

import com.archive.backend.software.domain.SoftwareId;

/** The competition results of a work. */
public record ListParticipationsQuery(SoftwareId software) {}
