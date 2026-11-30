package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.event.read.EventCompo;
import com.archive.backend.event.read.EventReadRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every compo of an event with all its entries, as the page of the event shows them. */
@Service
@RequiredArgsConstructor
public class ListEventCompoResultsHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public List<EventCompo> handle(ListEventCompoResultsQuery q) {
        if (!reads.eventExists(q.event().value())) {
            throw new EventNotFoundException();
        }
        return reads.eventCompos(q.event().value());
    }
}
