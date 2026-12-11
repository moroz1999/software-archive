package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoEntry;
import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.domain.compo.CompoRepository;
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
public class CorrectEntryHandler {

    private final CompoRepository repository;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(CorrectEntryCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo = repository.lock(c.event(), c.compo()).orElseThrow(CompoNotFoundException::new);
        CompoEntry entry = compo.correct(c.entry(), c.place(), c.notes());
        repository.save(compo);
        journal.save(JournalEntry.of(
                c.actor(),
                clock.instant(),
                JournalAction.COMPO_ENTRY_CORRECT,
                EntryRef.of(compo.getEvent()),
                EntryRef.of(entry.getWork().software()),
                c));
    }
}
