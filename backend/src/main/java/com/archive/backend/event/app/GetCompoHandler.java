package com.archive.backend.event.app;

import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.read.CompoDetails;
import com.archive.backend.event.read.EventReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetCompoHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public CompoDetails handle(GetCompoQuery q) {
        return reads.compo(q.event().value(), q.id().value(), q.actor().mayKeepEvents())
                .orElseThrow(CompoNotFoundException::new);
    }
}
