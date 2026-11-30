package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoRepository;
import com.archive.backend.event.domain.compo.KnownEvents;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateCompoHandler {

    private final CompoRepository repository;
    private final KnownEvents events;

    @Transactional
    public CompoId handle(CreateCompoCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo =
                Compo.create(new CompoId(UUID.randomUUID()), events.of(c.event()), c.title(), c.type(), c.resultsUrl());
        repository.save(compo);
        return compo.getId();
    }
}
