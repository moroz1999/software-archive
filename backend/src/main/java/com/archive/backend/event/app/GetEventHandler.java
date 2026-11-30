package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventNotFoundException;
import com.archive.backend.event.read.EventDetails;
import com.archive.backend.event.read.EventReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetEventHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public EventDetails handle(GetEventQuery q) {
        return reads.event(
                        q.id().value(), q.actor().mayKeepEvents(), q.language().code())
                .orElseThrow(EventNotFoundException::new);
    }
}
