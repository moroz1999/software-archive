package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoRepository;
import com.archive.backend.event.domain.compo.KnownEvents;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateCompoHandler {

    private final CompoRepository repository;
    private final KnownEvents events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public CompoId handle(CreateCompoCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo =
                Compo.create(new CompoId(UUID.randomUUID()), events.of(c.event()), c.title(), c.type(), c.resultsUrl());
        repository.save(compo);
        journal.save(JournalEntry.of(
                c.actor(), clock.instant(), JournalAction.COMPO_CREATE, EntryRef.of(compo.getEvent()), c));
        return compo.getId();
    }
}
