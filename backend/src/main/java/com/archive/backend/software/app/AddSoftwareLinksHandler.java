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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Adds links to software, each address of each type once: those it has stay as they are. */
@Service
@RequiredArgsConstructor
public class AddSoftwareLinksHandler {

    private final SoftwareRepository repository;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(AddSoftwareLinksCommand c) {
        if (c.links().isEmpty()) {
            return;
        }
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        software.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        c.links().forEach(link -> software.addLink(link, now));
        repository.save(software);
        journal.save(
                JournalEntry.of(c.actor(), now, JournalAction.SOFTWARE_ADD_LINKS, EntryRef.of(software.getId()), c));
    }
}
