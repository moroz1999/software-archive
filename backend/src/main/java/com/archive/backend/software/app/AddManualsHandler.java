package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Manual;
import com.archive.backend.software.domain.ManualFileRepository;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddManualsHandler {

    private final SoftwareRepository repository;
    private final ManualFileRepository files;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public List<Manual> handle(AddManualsCommand c) {
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        List<Manual> offered = c.uploads().stream()
                .map(upload ->
                        new Manual(new ManualId(UUID.randomUUID()), upload.format(), upload.name(), upload.size()))
                .toList();
        Instant now = clock.instant();
        // Checked before anything is stored: no file is kept for manuals that are refused.
        List<Manual> added = software.addManuals(offered, c.actor(), now);
        for (int i = 0; i < added.size(); i++) {
            files.store(added.get(i).id(), c.uploads().get(i));
        }
        repository.save(software);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.MANUALS_ADD, EntryRef.of(software.getId()), c));
        software.pullEvents().forEach(events::publishEvent);
        return added;
    }
}
