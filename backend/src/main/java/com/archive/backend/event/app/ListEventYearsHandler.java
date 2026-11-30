package com.archive.backend.event.app;

import com.archive.backend.event.read.EventReadRepository;
import com.archive.backend.event.read.EventYear;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListEventYearsHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public List<EventYear> handle(ListEventYearsQuery q) {
        return reads.years();
    }
}
