package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteManualHandler {

    private final SoftwareRepository repository;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteManualCommand c) {
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        Instant now = clock.instant();
        software.removeManual(c.manualId(), c.actor(), now);
        repository.save(software);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.MANUALS_DELETE, EntryRef.of(software.getId()), c));
        software.pullEvents().forEach(events::publishEvent);
    }
}
