package com.archive.backend.event.web;

import com.archive.backend.event.app.ListParticipationsHandler;
import com.archive.backend.event.app.ListParticipationsQuery;
import com.archive.backend.event.web.dto.SoftwareCompoEntriesDto;
import com.archive.backend.event.web.mapper.EventWebMapper;
import com.archive.backend.software.domain.SoftwareId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** The competition results of a work, for its page. */
@RestController
@RequiredArgsConstructor
public class SoftwareCompoEntriesController {

    private final ListParticipationsHandler handler;
    private final EventWebMapper webMapper;

    @GetMapping("/api/software/{id}/compo-entries")
    public List<SoftwareCompoEntriesDto> list(@PathVariable UUID id) {
        return handler.handle(new ListParticipationsQuery(new SoftwareId(id))).stream()
                .map(webMapper::toParticipations)
                .toList();
    }
}
