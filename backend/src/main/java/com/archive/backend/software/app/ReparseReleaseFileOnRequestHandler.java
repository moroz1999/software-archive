package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds the structure of a release file again when whoever may change the release asks for it; the parse runs in
 * the request, so its outcome is seen at once.
 */
@Service
@RequiredArgsConstructor
public class ReparseReleaseFileOnRequestHandler {

    private final SoftwareRepository repository;
    private final ReparseReleaseFileHandler reparse;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(ReparseReleaseFileOnRequestCommand c) {
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        software.requireReleaseFileReparsableBy(c.releaseId(), c.actor());
        reparse.handle(new ReparseReleaseFileCommand(c.releaseId()));
        journal.save(JournalEntry.of(
                c.actor(),
                clock.instant(),
                JournalAction.RELEASE_REPARSE_FILES,
                EntryRef.of(c.releaseId()),
                EntryRef.of(software.getId()),
                c));
    }
}
