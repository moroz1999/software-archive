package com.archive.backend.author.app;

import com.archive.backend.author.domain.Author;
import com.archive.backend.author.domain.AuthorNotFoundException;
import com.archive.backend.author.domain.AuthorRepository;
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
public class DeleteAuthorHandler {

    private final AuthorRepository repository;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteAuthorCommand c) {
        Author author = repository.findById(c.id()).orElseThrow(AuthorNotFoundException::new);
        author.requireChangeableBy(c.actor());
        author.delete();
        // Told before the deletion, while what the answers look up is still there (docs/backend.md).
        author.pullEvents().forEach(events::publishEvent);
        repository.delete(author);
        journal.save(JournalEntry.of(
                c.actor(), clock.instant(), JournalAction.PERSON_DELETE, EntryRef.of(author.getId()), c));
    }
}
