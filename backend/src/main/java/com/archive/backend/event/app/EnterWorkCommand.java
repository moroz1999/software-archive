package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.EntryNotes;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import org.jspecify.annotations.Nullable;

/** A work of the archive entered in a compo, with its place if one is recorded. */
public record EnterWorkCommand(
        Actor actor,
        EventId event,
        CompoId compo,
        SoftwareId software,
        @Nullable Placement place,
        @Nullable EntryNotes notes) {}
