package com.archive.backend.group.app;

import com.archive.backend.group.domain.Group;
import com.archive.backend.group.domain.GroupRepository;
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

/** Attaches a label of nobody to the group found out to be its owner (docs/domain/authors.md#label). */
@Service
@RequiredArgsConstructor
public class AttachLabelToGroupHandler {

    private final GroupRepository groups;
    private final LabelRepository labels;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(AttachLabelToGroupCommand c) {
        Label label = labels.lockOfNobody(c.label())
                .orElseThrow(() -> labels.exists(c.label()) ? new LabelOwnedException() : new LabelNotFoundException());
        Group group = groups.findById(c.group()).orElseThrow(LabelOwnerUnknownException::new);
        group.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        group.adopt(label, now);
        groups.save(group);
        journal.save(JournalEntry.of(
                c.actor(),
                now,
                JournalAction.LABEL_ATTACH_TO_GROUP,
                EntryRef.of(label.getId()),
                EntryRef.of(group.getId()),
                c));
        group.pullEvents().forEach(events::publishEvent);
    }
}
