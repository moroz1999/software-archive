package com.archive.backend.event.domain;

import com.archive.backend.geo.domain.Locations;
import com.archive.backend.shared.domain.ddd.AggregateRoot;
import com.archive.backend.user.domain.Actor;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

/**
 * One edition of a demoparty, or a competition on its own (docs/domain/events.md). An online event has no locations;
 * a physical one, or one of no known format, may have none while its venue is unknown.
 */
@Getter
@AggregateRoot
public final class Event {

    private final EventId id;
    private EventTitle title;
    private EventKind kind;
    private @Nullable EventFormat format;
    private EventDates dates;
    private @Nullable EventDescription description;
    private @Nullable EventWebsite website;
    private Locations locations;
    /** When the event was last changed (docs/domain/journal.md). */
    private Instant modifiedAt;

    public Event(
            EventId id,
            EventTitle title,
            EventKind kind,
            @Nullable EventFormat format,
            EventDates dates,
            @Nullable EventDescription description,
            @Nullable EventWebsite website,
            Locations locations,
            Instant modifiedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.modifiedAt = Objects.requireNonNull(modifiedAt, "modifiedAt");
        this.title = Objects.requireNonNull(title, "title");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.format = format;
        this.dates = Objects.requireNonNull(dates, "dates");
        this.description = description;
        this.website = website;
        this.locations = located(format, locations);
    }

    /** Events, their compos and results are kept by administrators only (docs/domain/users.md). */
    public static void requireKeptBy(Actor actor) {
        actor.requireAllowed(actor.mayKeepEvents());
    }

    /** Replaces every detail; the format and the locations are saved together. */
    public void edit(
            EventTitle title,
            EventKind kind,
            @Nullable EventFormat format,
            EventDates dates,
            @Nullable EventDescription description,
            @Nullable EventWebsite website,
            Locations locations,
            Instant now) {
        this.locations = located(format, locations);
        this.modifiedAt = Objects.requireNonNull(now, "now");
        this.title = Objects.requireNonNull(title, "title");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.format = format;
        this.dates = Objects.requireNonNull(dates, "dates");
        this.description = description;
        this.website = website;
    }

    /** Only an event without compos goes; its locations go with it, the places stay in the archive. */
    public void delete(EventCompos compos) {
        if (compos.anyIn(id)) {
            throw new EventHasComposException();
        }
    }

    private static Locations located(@Nullable EventFormat format, Locations locations) {
        Objects.requireNonNull(locations, "locations");
        if (format == EventFormat.ONLINE && !locations.all().isEmpty()) {
            throw new EventOnlineHasLocationsException();
        }
        return locations;
    }
}
