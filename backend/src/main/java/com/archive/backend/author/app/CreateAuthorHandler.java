package com.archive.backend.author.app;

import com.archive.backend.author.domain.Author;
import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.author.domain.AuthorRepository;
import com.archive.backend.geo.domain.Places;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.user.domain.AddedBy;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateAuthorHandler {

    private final AuthorRepository repository;
    private final Places places;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public AuthorId handle(CreateAuthorCommand c) {
        AddedBy addedBy = AddedBy.of(c.actor());
        AuthorId id = new AuthorId(UUID.randomUUID());
        Instant now = clock.instant();
        Author author =
                Author.create(id, c.realName(), c.notes(), c.labels(), places.locations(c.locations()), addedBy, now);
        repository.save(author);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.PERSON_CREATE, EntryRef.of(author.getId()), c));
        author.pullEvents().forEach(events::publishEvent);
        return author.getId();
    }
}
