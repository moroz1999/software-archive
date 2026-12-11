package com.archive.backend.group.app;

import com.archive.backend.geo.domain.Places;
import com.archive.backend.group.domain.Group;
import com.archive.backend.group.domain.GroupNotFoundException;
import com.archive.backend.group.domain.GroupRepository;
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

/** Fills the empty fields of a group from an import (docs/domain/imports.md#authors). */
@Service
@RequiredArgsConstructor
public class SupplementGroupHandler {

    private final GroupRepository repository;
    private final Places places;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(SupplementGroupCommand c) {
        Group group = repository.findById(c.id()).orElseThrow(GroupNotFoundException::new);
        group.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        group.supplement(places.locations(c.locations()), now);
        repository.save(group);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.GROUP_SUPPLEMENT, EntryRef.of(group.getId()), c));
        group.pullEvents().forEach(events::publishEvent);
    }
}
