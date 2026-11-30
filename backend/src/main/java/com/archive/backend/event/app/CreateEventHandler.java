package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.geo.domain.Places;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateEventHandler {

    private final EventRepository repository;
    private final Places places;

    @Transactional
    public EventId handle(CreateEventCommand c) {
        Event.requireKeptBy(c.actor());
        Event event = new Event(
                new EventId(UUID.randomUUID()),
                c.title(),
                c.kind(),
                c.format(),
                c.dates(),
                c.description(),
                c.website(),
                places.locations(c.locations()));
        repository.save(event);
        return event.getId();
    }
}
