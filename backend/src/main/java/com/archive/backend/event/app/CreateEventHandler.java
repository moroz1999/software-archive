package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.geo.domain.Places;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateEventHandler {

    private final EventRepository repository;
    private final Places places;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public EventId handle(CreateEventCommand c) {
        Event.requireKeptBy(c.actor());
        Instant now = clock.instant();
        Event event = new Event(
                new EventId(UUID.randomUUID()),
                c.title(),
                c.kind(),
                c.format(),
                c.dates(),
                c.description(),
                c.website(),
                places.locations(c.locations()),
                now);
        repository.save(event);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.EVENT_CREATE, EntryRef.of(event.getId()), c));
        return event.getId();
    }
}
