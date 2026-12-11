package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoEntry;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.domain.compo.CompoRepository;
import com.archive.backend.event.domain.compo.EnteredWorks;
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
public class EnterWorkHandler {

    private final CompoRepository repository;
    private final EnteredWorks works;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public CompoEntryId handle(EnterWorkCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo = repository.lock(c.event(), c.compo()).orElseThrow(CompoNotFoundException::new);
        CompoEntry entry =
                compo.enter(new CompoEntryId(UUID.randomUUID()), works.of(c.software()), c.place(), c.notes());
        repository.save(compo);
        journal.save(JournalEntry.of(
                c.actor(),
                clock.instant(),
                JournalAction.COMPO_ENTRY_ENTER,
                EntryRef.of(compo.getEvent()),
                EntryRef.of(entry.getWork().software()),
                c));
        return entry.getId();
    }
}
