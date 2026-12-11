package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.shared.domain.ddd.AggregateRoot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

/**
 * A competition held inside one event, under its official title (docs/domain/events.md). It owns its results: every
 * entry is changed through it, one by one, and a work enters it once.
 */
@Getter
@AggregateRoot
public final class Compo {

    private final CompoId id;
    private final EventId event;
    private CompoTitle title;
    private @Nullable CompoType type;
    private @Nullable ResultsUrl resultsUrl;

    @Getter(lombok.AccessLevel.NONE)
    private final List<CompoEntry> entries;

    public Compo(
            CompoId id,
            EventId event,
            CompoTitle title,
            @Nullable CompoType type,
            @Nullable ResultsUrl resultsUrl,
            List<CompoEntry> entries) {
        this.id = Objects.requireNonNull(id, "id");
        this.event = Objects.requireNonNull(event, "event");
        this.title = Objects.requireNonNull(title, "title");
        this.type = type;
        this.resultsUrl = resultsUrl;
        this.entries = new ArrayList<>(entries);
    }

    /** A new compo of an event known to be in the archive, with no entries yet. */
    public static Compo create(
            CompoId id, KnownEvent event, CompoTitle title, @Nullable CompoType type, @Nullable ResultsUrl resultsUrl) {
        return new Compo(id, event.id(), title, type, resultsUrl, List.of());
    }

    public List<CompoEntry> entries() {
        return List.copyOf(entries);
    }

    /** A new title or type keeps every entry and link. */
    public void edit(CompoTitle title, @Nullable CompoType type, @Nullable ResultsUrl resultsUrl) {
        this.title = Objects.requireNonNull(title, "title");
        this.type = type;
        this.resultsUrl = resultsUrl;
    }

    /** Enters a work once: entering it again changes nothing of the entry kept. */
    public CompoEntry enter(CompoEntryId id, EnteredWork work, @Nullable Placement place, @Nullable EntryNotes notes) {
        if (entries.stream().anyMatch(entry -> entry.getWork().equals(work))) {
            throw new CompoEntryDuplicateException();
        }
        CompoEntry entry = new CompoEntry(id, work, place, notes);
        entries.add(entry);
        return entry;
    }

    /** Corrects the place and the notes of an entry; hands the entry back. */
    public CompoEntry correct(CompoEntryId id, @Nullable Placement place, @Nullable EntryNotes notes) {
        CompoEntry entry = entry(id);
        entry.correct(place, notes);
        return entry;
    }

    /** Takes an entry out; hands it back. */
    public CompoEntry remove(CompoEntryId id) {
        CompoEntry entry = entry(id);
        entries.remove(entry);
        return entry;
    }

    /** Only a compo without entries goes. */
    public void delete() {
        if (!entries.isEmpty()) {
            throw new CompoHasEntriesException();
        }
    }

    private CompoEntry entry(CompoEntryId id) {
        return entries.stream()
                .filter(entry -> entry.getId().equals(id))
                .findFirst()
                .orElseThrow(CompoEntryNotFoundException::new);
    }
}
