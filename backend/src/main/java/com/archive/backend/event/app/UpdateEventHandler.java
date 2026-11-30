package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.geo.domain.Places;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateEventHandler {

    private final EventRepository repository;
    private final Places places;

    @Transactional
    public void handle(UpdateEventCommand c) {
        Event.requireKeptBy(c.actor());
        Event event = repository.lock(c.id()).orElseThrow(EventNotFoundException::new);
        event.edit(
                c.title(),
                c.kind(),
                c.format(),
                c.dates(),
                c.description(),
                c.website(),
                places.locations(c.locations()));
        repository.save(event);
    }
}
