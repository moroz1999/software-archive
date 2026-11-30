package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.user.domain.Actor;

public record DeleteEventCommand(Actor actor, EventId id) {}
