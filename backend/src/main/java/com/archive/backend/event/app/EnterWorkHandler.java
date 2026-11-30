package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.domain.compo.CompoRepository;
import com.archive.backend.event.domain.compo.EnteredWorks;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EnterWorkHandler {

    private final CompoRepository repository;
    private final EnteredWorks works;

    @Transactional
    public CompoEntryId handle(EnterWorkCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo = repository.lock(c.event(), c.compo()).orElseThrow(CompoNotFoundException::new);
        CompoEntryId entry = compo.enter(
                        new CompoEntryId(UUID.randomUUID()), works.of(c.software()), c.place(), c.notes())
                .getId();
        repository.save(compo);
        return entry;
    }
}
