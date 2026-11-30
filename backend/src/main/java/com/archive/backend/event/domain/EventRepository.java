package com.archive.backend.event.domain;

import java.util.Optional;

/** The events of the archive with their locations; loading one locks it until the transaction ends. */
public interface EventRepository {

    Optional<Event> lock(EventId id);

    void save(Event event);

    void delete(Event event);
}
