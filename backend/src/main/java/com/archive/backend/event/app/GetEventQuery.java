package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;

public record GetEventQuery(Actor actor, EventId id, Language language) {}
