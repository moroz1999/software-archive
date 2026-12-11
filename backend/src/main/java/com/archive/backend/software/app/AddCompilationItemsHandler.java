package com.archive.backend.software.app;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareCompilationSets;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwareRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddCompilationItemsHandler {

    private final SoftwareRepository software;
    private final SoftwareCompilationSets compilationSets;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public SoftwareId handle(AddCompilationItemsCommand command) {
        Software compilation = software.findById(command.compilation()).orElseThrow(SoftwareNotFoundException::new);
        compilation.requireChangeableBy(command.actor());
        Set<SoftwareId> contents =
                new HashSet<>(compilation.getCompilationItems().ids());
        if (contents.addAll(command.programs())) {
            Instant now = clock.instant();
            compilation.changeCompilationItems(compilationSets.of(compilation.getId(), contents), now);
            software.save(compilation);
            journal.save(JournalEntry.of(
                    command.actor(),
                    now,
                    JournalAction.SOFTWARE_ADD_COMPILATION_ITEMS,
                    EntryRef.of(compilation.getId()),
                    command));
        }
        return compilation.getId();
    }
}
