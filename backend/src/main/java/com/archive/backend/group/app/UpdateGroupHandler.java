package com.archive.backend.group.app;

import com.archive.backend.geo.domain.Places;
import com.archive.backend.group.domain.Group;
import com.archive.backend.group.domain.GroupMemberSets;
import com.archive.backend.group.domain.GroupNotFoundException;
import com.archive.backend.group.domain.GroupRepository;
import com.archive.backend.group.domain.GroupTypes;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.user.domain.AddedBy;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateGroupHandler {

    private final GroupRepository repository;
    private final GroupTypes groupTypes;
    private final Places places;
    private final GroupMemberSets memberSets;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(UpdateGroupCommand c) {
        Group group = repository.findById(c.id()).orElseThrow(GroupNotFoundException::new);
        group.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        group.edit(
                c.name(),
                c.notes(),
                groupTypes.of(c.types()),
                c.labels(),
                places.locations(c.locations()),
                AddedBy.of(c.actor()),
                now);
        group.changeMembers(memberSets.of(c.members()), now);
        repository.save(group);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.GROUP_UPDATE, EntryRef.of(group.getId()), c));
        group.pullEvents().forEach(events::publishEvent);
    }
}
