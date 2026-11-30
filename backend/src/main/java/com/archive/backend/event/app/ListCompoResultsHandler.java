package com.archive.backend.event.app;

import com.archive.backend.event.domain.compo.CompoNotFoundException;
import com.archive.backend.event.read.CompoResult;
import com.archive.backend.event.read.EventReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListCompoResultsHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public Page<CompoResult> handle(ListCompoResultsQuery q) {
        if (reads.compo(q.event().value(), q.compo().value(), false).isEmpty()) {
            throw new CompoNotFoundException();
        }
        return reads.results(q.compo().value(), q.pageable(), q.language().code());
    }
}
