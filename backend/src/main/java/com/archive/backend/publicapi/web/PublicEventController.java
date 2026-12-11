package com.archive.backend.publicapi.web;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.publicapi.app.GetPublicEventHandler;
import com.archive.backend.publicapi.app.GetPublicEventQuery;
import com.archive.backend.publicapi.app.ListPublicEventsHandler;
import com.archive.backend.publicapi.app.ListPublicEventsQuery;
import com.archive.backend.publicapi.domain.PublicPage;
import com.archive.backend.publicapi.web.dto.PublicEventDto;
import com.archive.backend.publicapi.web.dto.PublicEventItemDto;
import com.archive.backend.publicapi.web.mapper.PublicWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Demoparties and competitions for any outside reader (docs/features/public-api.md). */
@RestController
@RequestMapping(PublicApi.ROOT + "/events")
@RequiredArgsConstructor
public class PublicEventController {

    private final ListPublicEventsHandler listEvents;
    private final GetPublicEventHandler getEvent;
    private final PublicWebMapper mapper;

    @Operation(summary = "All events, in the order of ids")
    @GetMapping
    public Page<PublicEventItemDto> listEvents(
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listEvents
                .handle(new ListPublicEventsQuery(modifiedSince, new PublicPage(page, size)))
                .map(mapper::toEventItem);
    }

    @Operation(summary = "One event, with its compos and their results")
    @GetMapping("/{id}")
    public PublicEventDto getEvent(@PathVariable UUID id) {
        return mapper.toEvent(getEvent.handle(new GetPublicEventQuery(new EventId(id))));
    }
}
