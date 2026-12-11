package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.geo.domain.Places;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateEventHandler {

    private final EventRepository repository;
    private final Places places;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(UpdateEventCommand c) {
        Event.requireKeptBy(c.actor());
        Event event = repository.lock(c.id()).orElseThrow(EventNotFoundException::new);
        Instant now = clock.instant();
        event.edit(
                c.title(),
                c.kind(),
                c.format(),
                c.dates(),
                c.description(),
                c.website(),
                places.locations(c.locations()),
                now);
        repository.save(event);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.EVENT_UPDATE, EntryRef.of(event.getId()), c));
    }
}
