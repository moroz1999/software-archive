package com.archive.backend.event.app;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.domain.compo.CompoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RemoveEntryHandler {

    private final CompoRepository repository;

    @Transactional
    public void handle(RemoveEntryCommand c) {
        Event.requireKeptBy(c.actor());
        Compo compo = repository.lock(c.event(), c.compo()).orElseThrow(CompoNotFoundException::new);
        compo.remove(c.entry());
        repository.save(compo);
    }
}
