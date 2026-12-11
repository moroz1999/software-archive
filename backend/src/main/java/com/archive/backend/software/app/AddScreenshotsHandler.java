package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.Screenshot;
import com.archive.backend.software.domain.ScreenshotId;
import com.archive.backend.software.domain.ScreenshotPictureRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import com.archive.backend.user.domain.Actor;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddScreenshotsHandler {

    private final SoftwareRepository repository;
    private final ScreenshotPictureRepository files;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public List<Screenshot> handle(AddScreenshotsCommand c) {
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        List<Screenshot> offered = c.images().stream()
                .map(image ->
                        new Screenshot(new ScreenshotId(UUID.randomUUID()), image.format(), image.name(), image.size()))
                .toList();
        // Checked before anything is stored: no picture is kept for screenshots that are refused.
        ReleaseId releaseId = c.releaseId();
        Instant now = clock.instant();
        List<Screenshot> added = releaseId == null
                ? software.addPictures(c.gallery(), offered, c.actor(), now)
                : software.addScreenshots(releaseId, offered, c.actor(), now);
        for (int i = 0; i < added.size(); i++) {
            files.store(added.get(i).id(), c.images().get(i));
        }
        repository.save(software);
        record(software, releaseId, c, c.actor(), now);
        software.pullEvents().forEach(events::publishEvent);
        return added;
    }

    /** Pictures of the software itself are done to it; screenshots of a release to the release of the software. */
    private void record(Software software, @Nullable ReleaseId releaseId, Object c, Actor actor, Instant now) {
        EntryRef subject = EntryRef.of(software.getId());
        journal.save(
                releaseId == null
                        ? JournalEntry.of(actor, now, JournalAction.PICTURES_ADD, subject, c)
                        : JournalEntry.of(actor, now, JournalAction.PICTURES_ADD, EntryRef.of(releaseId), subject, c));
    }
}
