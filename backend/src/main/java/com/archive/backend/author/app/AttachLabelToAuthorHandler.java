package com.archive.backend.author.app;

import com.archive.backend.author.domain.Author;
import com.archive.backend.author.domain.AuthorRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.label.domain.Label;
import com.archive.backend.label.domain.LabelNotFoundException;
import com.archive.backend.label.domain.LabelOwnedException;
import com.archive.backend.label.domain.LabelOwnerUnknownException;
import com.archive.backend.label.domain.LabelRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Attaches a label of nobody to the author found out to be its owner (docs/domain/authors.md#label). */
@Service
@RequiredArgsConstructor
public class AttachLabelToAuthorHandler {

    private final AuthorRepository authors;
    private final LabelRepository labels;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(AttachLabelToAuthorCommand c) {
        Label label = labels.lockOfNobody(c.label().label())
                .orElseThrow(() ->
                        labels.exists(c.label().label()) ? new LabelOwnedException() : new LabelNotFoundException());
        Author author = authors.findById(c.author()).orElseThrow(LabelOwnerUnknownException::new);
        author.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        author.adopt(label, c.label().display(), now);
        authors.save(author);
        journal.save(JournalEntry.of(
                c.actor(),
                now,
                JournalAction.LABEL_ATTACH_TO_PERSON,
                EntryRef.of(label.getId()),
                EntryRef.of(author.getId()),
                c));
        author.pullEvents().forEach(events::publishEvent);
    }
}
