package com.archive.backend.software.app;

import com.archive.backend.category.domain.CategorySets;
import com.archive.backend.hardware.domain.HardwareSets;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareCompilationSets;
import com.archive.backend.software.domain.SoftwareCreditSets;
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
public class UpdateSoftwareHandler {

    private final SoftwareRepository repository;
    private final HardwareSets hardwareSets;
    private final CategorySets categorySets;
    private final SoftwareCreditSets creditSets;
    private final SoftwareCompilationSets compilationSets;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(UpdateSoftwareCommand c) {
        Software software = repository.findById(c.id()).orElseThrow(SoftwareNotFoundException::new);
        software.requireChangeableBy(c.actor());
        Instant now = clock.instant();
        software.edit(
                c.title(),
                c.description(),
                c.releaseDate(),
                hardwareSets.of(c.platform(), c.hardware()),
                categorySets.of(c.categories()),
                now);
        software.changeCredits(creditSets.of(c.credits()), now);
        software.changePreservation(c.preservation(), now);
        software.changeLineage(c.lineage(), now);
        software.changeInstructions(c.instructions(), now);
        var homepage = c.homepage();
        if (homepage != null) {
            software.addHomepage(homepage, now);
        }
        var programs = c.compilationItemIds();
        if (programs != null) {
            software.changeCompilationItems(compilationSets.of(software.getId(), programs), now);
        }
        repository.save(software);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.SOFTWARE_UPDATE, EntryRef.of(software.getId()), c));
        software.pullEvents().forEach(events::publishEvent);
    }
}
