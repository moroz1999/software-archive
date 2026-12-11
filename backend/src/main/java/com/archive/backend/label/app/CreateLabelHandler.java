package com.archive.backend.label.app;

import com.archive.backend.geo.domain.Places;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.label.domain.Label;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.label.domain.LabelRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adds a label of nobody, by hand or by an import, added by whoever gives it (docs/domain/authors.md#label).
 */
@Service
@RequiredArgsConstructor
public class CreateLabelHandler {

    private final LabelRepository repository;
    private final Places places;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public LabelId handle(CreateLabelCommand c) {
        LabelId id = new LabelId(UUID.randomUUID());
        Instant now = clock.instant();
        Label label = Label.create(id, c.name(), places.locations(c.locations()), c.actor(), now);
        repository.save(label);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.LABEL_CREATE, EntryRef.of(label.getId()), c));
        label.pullEvents().forEach(events::publishEvent);
        return label.getId();
    }
}
