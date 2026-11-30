package com.archive.backend.event.app;

import com.archive.backend.event.read.EventParticipations;
import com.archive.backend.event.read.EventReadRepository;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListParticipationsHandler {

    private final EventReadRepository reads;

    @Transactional(readOnly = true)
    public List<EventParticipations> handle(ListParticipationsQuery q) {
        if (!reads.softwareExists(q.software().value())) {
            throw new SoftwareNotFoundException();
        }
        return reads.participations(q.software().value());
    }
}
