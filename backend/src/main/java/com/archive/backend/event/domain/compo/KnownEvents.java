package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventNotFoundException;

/** Checks the event a compo is added to against the archive. */
public class KnownEvents {

    private final ArchivedEvents events;

    public KnownEvents(ArchivedEvents events) {
        this.events = events;
    }

    public KnownEvent of(EventId event) {
        if (!events.holds(event)) {
            throw new EventNotFoundException();
        }
        return KnownEvent.checked(event);
    }
}
