package com.archive.backend.publicapi.app;

import com.archive.backend.event.domain.EventId;

/** One event for an outside reader. */
public record GetPublicEventQuery(EventId id) {}
