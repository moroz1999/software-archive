package com.archive.backend.event.domain.compo;

import java.util.Objects;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

/** A work in the results of a compo, with its place if one is recorded and its notes. */
@Getter
public final class CompoEntry {

    private final CompoEntryId id;
    private final EnteredWork work;
    private @Nullable Placement place;
    private @Nullable EntryNotes notes;

    public CompoEntry(CompoEntryId id, EnteredWork work, @Nullable Placement place, @Nullable EntryNotes notes) {
        this.id = Objects.requireNonNull(id, "id");
        this.work = Objects.requireNonNull(work, "work");
        this.place = place;
        this.notes = notes;
    }

    void correct(@Nullable Placement place, @Nullable EntryNotes notes) {
        this.place = place;
        this.notes = notes;
    }
}
