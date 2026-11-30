package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.EntryNotes;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.user.domain.Actor;
import org.jspecify.annotations.Nullable;

/** The place and the notes of one entry replaced. */
public record CorrectEntryCommand(
        Actor actor,
        EventId event,
        CompoId compo,
        CompoEntryId entry,
        @Nullable Placement place,
        @Nullable EntryNotes notes) {}
