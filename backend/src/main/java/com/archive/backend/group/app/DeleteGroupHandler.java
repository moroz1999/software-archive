package com.archive.backend.group.app;

import com.archive.backend.group.domain.Group;
import com.archive.backend.group.domain.GroupNotFoundException;
import com.archive.backend.group.domain.GroupRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteGroupHandler {

    private final GroupRepository repository;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteGroupCommand c) {
        Group group = repository.findById(c.id()).orElseThrow(GroupNotFoundException::new);
        group.requireChangeableBy(c.actor());
        group.delete();
        // Told before the deletion, while what the answers look up is still there (docs/backend.md).
        group.pullEvents().forEach(events::publishEvent);
        repository.delete(group);
        journal.save(
                JournalEntry.of(c.actor(), clock.instant(), JournalAction.GROUP_DELETE, EntryRef.of(group.getId()), c));
    }
}
