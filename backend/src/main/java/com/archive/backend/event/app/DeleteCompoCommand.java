package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.user.domain.Actor;

public record DeleteCompoCommand(Actor actor, EventId event, CompoId compo) {}
