package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.user.domain.Actor;

public record RemoveEntryCommand(Actor actor, EventId event, CompoId compo, CompoEntryId entry) {}
