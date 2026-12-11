package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import com.archive.backend.user.domain.Actor;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteScreenshotHandler {

    private final SoftwareRepository repository;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteScreenshotCommand c) {
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        ReleaseId releaseId = c.releaseId();
        Instant now = clock.instant();

        if (releaseId == null) {
            software.removePicture(c.gallery(), c.screenshotId(), c.actor(), now);
        } else {
            software.removeScreenshot(releaseId, c.screenshotId(), c.actor(), now);
        }
        repository.save(software);
        record(software, releaseId, c, c.actor(), now);
        software.pullEvents().forEach(events::publishEvent);
    }

    /** Pictures of the software itself are done to it; screenshots of a release to the release of the software. */
    private void record(Software software, @Nullable ReleaseId releaseId, Object c, Actor actor, Instant now) {
        EntryRef subject = EntryRef.of(software.getId());
        journal.save(
                releaseId == null
                        ? JournalEntry.of(actor, now, JournalAction.PICTURES_DELETE, subject, c)
                        : JournalEntry.of(
                                actor, now, JournalAction.PICTURES_DELETE, EntryRef.of(releaseId), subject, c));
    }
}
