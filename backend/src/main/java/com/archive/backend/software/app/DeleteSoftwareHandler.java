package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import com.archive.backend.software.domain.SoftwareResults;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteSoftwareHandler {

    private final SoftwareRepository repository;
    private final SoftwareResults results;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteSoftwareCommand c) {
        Software software = repository.findById(c.id()).orElseThrow(SoftwareNotFoundException::new);
        software.requireChangeableBy(c.actor());
        software.delete(results);
        // Told before the deletion, while what the answers look up is still there (docs/backend.md).
        software.pullEvents().forEach(events::publishEvent);
        repository.delete(software);
        journal.save(JournalEntry.of(
                c.actor(), clock.instant(), JournalAction.SOFTWARE_DELETE, EntryRef.of(software.getId()), c));
    }
}
