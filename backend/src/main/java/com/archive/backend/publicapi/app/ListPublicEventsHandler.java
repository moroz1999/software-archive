package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.read.EventItem;
import com.archive.backend.publicapi.read.PublicEventReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPublicEventsHandler {

    private final PublicEventReadRepository reads;

    @Transactional(readOnly = true)
    public Page<EventItem> handle(ListPublicEventsQuery q) {
        return reads.findEvents(q.modifiedSince(), q.page().number(), q.page().size());
    }
}
