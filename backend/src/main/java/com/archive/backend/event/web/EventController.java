package com.archive.backend.event.web;

import com.archive.backend.event.app.CreateEventHandler;
import com.archive.backend.event.app.DeleteEventCommand;
import com.archive.backend.event.app.DeleteEventHandler;
import com.archive.backend.event.app.GetEventHandler;
import com.archive.backend.event.app.GetEventQuery;
import com.archive.backend.event.app.ListEventCompoResultsHandler;
import com.archive.backend.event.app.ListEventCompoResultsQuery;
import com.archive.backend.event.app.ListEventYearsHandler;
import com.archive.backend.event.app.ListEventYearsQuery;
import com.archive.backend.event.app.ListEventsHandler;
import com.archive.backend.event.app.ListEventsQuery;
import com.archive.backend.event.app.UpdateEventHandler;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.web.dto.CompoResultsDto;
import com.archive.backend.event.web.dto.CreatedDto;
import com.archive.backend.event.web.dto.EventCatalogItemDto;
import com.archive.backend.event.web.dto.EventDetailsDto;
import com.archive.backend.event.web.dto.EventRequestDto;
import com.archive.backend.event.web.dto.EventYearDto;
import com.archive.backend.event.web.mapper.EventWebMapper;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Demoparties and competitions: their catalog, pages and editing (docs/features/events.md). */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final ListEventsHandler listHandler;
    private final ListEventYearsHandler yearsHandler;
    private final GetEventHandler getHandler;
    private final ListEventCompoResultsHandler resultsHandler;
    private final CreateEventHandler createHandler;
    private final UpdateEventHandler updateHandler;
    private final DeleteEventHandler deleteHandler;
    private final EventWebMapper webMapper;

    @GetMapping
    public Page<EventCatalogItemDto> list(
            @RequestParam(required = false) @Nullable Integer year,
            @RequestParam(required = false) @Parameter(schema = @Schema(ref = "EventKind")) @Nullable String kind,
            @RequestParam(required = false) @Parameter(schema = @Schema(ref = "EventOrder")) @Nullable String order,
            Language language,
            @PageableDefault(size = ListEventsQuery.PAGE_SIZE) Pageable pageable) {
        return listHandler
                .handle(webMapper.toListQuery(year, kind, order, pageable, language))
                .map(webMapper::toCatalogItem);
    }

    @GetMapping("/years")
    public List<EventYearDto> years() {
        return yearsHandler.handle(new ListEventYearsQuery()).stream()
                .map(webMapper::toYear)
                .toList();
    }

    @GetMapping("/{id}")
    public EventDetailsDto get(Actor actor, @PathVariable UUID id, Language language) {
        return webMapper.toDetails(getHandler.handle(new GetEventQuery(actor, new EventId(id), language)));
    }

    /** Every compo of the event with all its entries, each work as a card. */
    @GetMapping("/{id}/results")
    public List<CompoResultsDto> results(@PathVariable UUID id) {
        return resultsHandler.handle(new ListEventCompoResultsQuery(new EventId(id))).stream()
                .map(webMapper::toCompoResults)
                .toList();
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ResponseEntity<CreatedDto> create(Actor actor, @RequestBody EventRequestDto request) {
        EventId id = createHandler.handle(webMapper.toCreate(actor, request));
        return ResponseEntity.created(URI.create("/api/events/" + id.value())).body(new CreatedDto(id.value()));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(Actor actor, @PathVariable UUID id, @RequestBody EventRequestDto request) {
        updateHandler.handle(webMapper.toUpdate(actor, id, request));
    }

    /** Deletes an event without compos, with its locations. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Actor actor, @PathVariable UUID id) {
        deleteHandler.handle(new DeleteEventCommand(actor, new EventId(id)));
    }
}
