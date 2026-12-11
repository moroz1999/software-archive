package com.archive.backend.author.app;

import com.archive.backend.author.domain.Author;
import com.archive.backend.author.domain.AuthorNotFoundException;
import com.archive.backend.author.domain.AuthorRepository;
import com.archive.backend.geo.domain.Places;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fills the empty fields of a person from an import (docs/domain/imports.md#authors). */
@Service
@RequiredArgsConstructor
public class SupplementAuthorHandler {

    private final AuthorRepository repository;
    private final Places places;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(SupplementAuthorCommand c) {
        Author author = repository.findById(c.id()).orElseThrow(AuthorNotFoundException::new);
        author.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        author.supplement(c.realName(), places.locations(c.locations()), now);
        repository.save(author);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.PERSON_SUPPLEMENT, EntryRef.of(author.getId()), c));
        author.pullEvents().forEach(events::publishEvent);
    }
}
