package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventOrder;
import com.archive.backend.event.read.EventCatalogItem;
import com.archive.backend.event.read.EventReadRepository;
import java.time.Year;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListEventsHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public Page<EventCatalogItem> handle(ListEventsQuery q) {
        Year year = q.year();
        EventKind kind = q.kind();
        return reads.catalog(
                year == null ? null : year.getValue(),
                kind == null ? null : kind.code(),
                q.order() == EventOrder.TITLE,
                q.pageable(),
                q.language().code());
    }
}
