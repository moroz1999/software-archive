package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventCompos;
import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteEventHandler {

    private final EventRepository repository;
    private final EventCompos compos;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteEventCommand c) {
        Event.requireKeptBy(c.actor());
        Event event = repository.lock(c.id()).orElseThrow(EventNotFoundException::new);
        event.delete(compos);
        repository.delete(event);
        journal.save(
                JournalEntry.of(c.actor(), clock.instant(), JournalAction.EVENT_DELETE, EntryRef.of(event.getId()), c));
    }
}
