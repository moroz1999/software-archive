package com.archive.backend.publicapi.app;

import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.publicapi.read.EventEntry;
import com.archive.backend.publicapi.read.PublicEventReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicEventHandler {

    private final PublicEventReadRepository reads;

    @Transactional(readOnly = true)
    public EventEntry handle(GetPublicEventQuery q) {
        return reads.findEvent(q.id().value()).orElseThrow(EventNotFoundException::new);
    }
}
