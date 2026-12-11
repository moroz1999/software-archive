package com.archive.backend.software.app;

import com.archive.backend.hardware.domain.HardwareSets;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Release;
import com.archive.backend.software.domain.ReleaseArchive;
import com.archive.backend.software.domain.ReleaseArchiveId;
import com.archive.backend.software.domain.ReleaseArchiveRepository;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareCreditSets;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import com.archive.backend.user.domain.AddedBy;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateReleaseHandler {

    private final SoftwareRepository repository;
    private final HardwareSets hardwareSets;
    private final ReleaseArchiveRepository archiveFiles;
    private final SoftwareCreditSets creditSets;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public ReleaseId handle(CreateReleaseCommand c) {
        AddedBy addedBy = AddedBy.of(c.actor());
        Software software = repository.findById(c.softwareId()).orElseThrow(SoftwareNotFoundException::new);
        ReleaseId id = new ReleaseId(UUID.randomUUID());
        Instant now = clock.instant();
        ReleaseArchiveUpload upload = c.archive();
        @Nullable
        ReleaseArchive archive = upload == null
                ? null
                : new ReleaseArchive(new ReleaseArchiveId(UUID.randomUUID()), upload.fileName(), upload.size());
        Release added = software.addRelease(
                id,
                c.content(),
                hardwareSets.of(software.getPlatform(), c.hardware()),
                addedBy,
                archive,
                creditSets.of(c.credits()),
                now);
        if (upload != null) {
            archiveFiles.store(Objects.requireNonNull(archive).id(), upload);
        }
        repository.save(software);
        journal.save(JournalEntry.of(
                c.actor(),
                now,
                JournalAction.RELEASE_CREATE,
                EntryRef.of(added.id()),
                EntryRef.of(software.getId()),
                c));
        software.pullEvents().forEach(events::publishEvent);
        return added.id();
    }
}
