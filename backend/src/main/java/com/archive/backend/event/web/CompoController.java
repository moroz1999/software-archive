package com.archive.backend.event.web;

import com.archive.backend.event.app.CorrectEntryHandler;
import com.archive.backend.event.app.CreateCompoHandler;
import com.archive.backend.event.app.DeleteCompoCommand;
import com.archive.backend.event.app.DeleteCompoHandler;
import com.archive.backend.event.app.EnterWorkHandler;
import com.archive.backend.event.app.GetCompoHandler;
import com.archive.backend.event.app.GetCompoQuery;
import com.archive.backend.event.app.ListCompoResultsHandler;
import com.archive.backend.event.app.ListCompoResultsQuery;
import com.archive.backend.event.app.RemoveEntryCommand;
import com.archive.backend.event.app.RemoveEntryHandler;
import com.archive.backend.event.app.UpdateCompoHandler;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.web.dto.CompoDetailsDto;
import com.archive.backend.event.web.dto.CompoEntryCorrectionDto;
import com.archive.backend.event.web.dto.CompoEntryDto;
import com.archive.backend.event.web.dto.CompoEntryRequestDto;
import com.archive.backend.event.web.dto.CompoRequestDto;
import com.archive.backend.event.web.dto.CreatedDto;
import com.archive.backend.event.web.mapper.EventWebMapper;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The compos of an event and their results, entry by entry; a compo is found only under its own event. */
@RestController
@RequestMapping("/api/events/{eventId}/compos")
@RequiredArgsConstructor
public class CompoController {

    private final GetCompoHandler getHandler;
    private final ListCompoResultsHandler resultsHandler;
    private final CreateCompoHandler createHandler;
    private final UpdateCompoHandler updateHandler;
    private final DeleteCompoHandler deleteHandler;
    private final EnterWorkHandler enterHandler;
    private final CorrectEntryHandler correctHandler;
    private final RemoveEntryHandler removeHandler;
    private final EventWebMapper webMapper;

    @GetMapping("/{compoId}")
    public CompoDetailsDto get(Actor actor, @PathVariable UUID eventId, @PathVariable UUID compoId) {
        return webMapper.toCompo(
                getHandler.handle(new GetCompoQuery(actor, new EventId(eventId), new CompoId(compoId))));
    }

    @GetMapping("/{compoId}/entries")
    public Page<CompoEntryDto> entries(
            @PathVariable UUID eventId,
            @PathVariable UUID compoId,
            Language language,
            @PageableDefault(size = ListCompoResultsQuery.PAGE_SIZE) Pageable pageable) {
        return resultsHandler
                .handle(new ListCompoResultsQuery(new EventId(eventId), new CompoId(compoId), pageable, language))
                .map(webMapper::toEntry);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ResponseEntity<CreatedDto> create(
            Actor actor, @PathVariable UUID eventId, @RequestBody CompoRequestDto request) {
        CompoId id = createHandler.handle(webMapper.toCreateCompo(actor, eventId, request));
        return ResponseEntity.created(URI.create("/api/events/" + eventId + "/compos/" + id.value()))
                .body(new CreatedDto(id.value()));
    }

    @PutMapping("/{compoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(
            Actor actor, @PathVariable UUID eventId, @PathVariable UUID compoId, @RequestBody CompoRequestDto request) {
        updateHandler.handle(webMapper.toUpdateCompo(actor, eventId, compoId, request));
    }

    /** Deletes a compo without entries. */
    @DeleteMapping("/{compoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Actor actor, @PathVariable UUID eventId, @PathVariable UUID compoId) {
        deleteHandler.handle(new DeleteCompoCommand(actor, new EventId(eventId), new CompoId(compoId)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{compoId}/entries")
    public ResponseEntity<CreatedDto> enter(
            Actor actor,
            @PathVariable UUID eventId,
            @PathVariable UUID compoId,
            @RequestBody CompoEntryRequestDto request) {
        CompoEntryId id = enterHandler.handle(webMapper.toEnter(actor, eventId, compoId, request));
        return ResponseEntity.created(
                        URI.create("/api/events/" + eventId + "/compos/" + compoId + "/entries/" + id.value()))
                .body(new CreatedDto(id.value()));
    }

    @PutMapping("/{compoId}/entries/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void correct(
            Actor actor,
            @PathVariable UUID eventId,
            @PathVariable UUID compoId,
            @PathVariable UUID entryId,
            @RequestBody CompoEntryCorrectionDto request) {
        correctHandler.handle(webMapper.toCorrect(actor, eventId, compoId, entryId, request));
    }

    @DeleteMapping("/{compoId}/entries/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            Actor actor, @PathVariable UUID eventId, @PathVariable UUID compoId, @PathVariable UUID entryId) {
        removeHandler.handle(
                new RemoveEntryCommand(actor, new EventId(eventId), new CompoId(compoId), new CompoEntryId(entryId)));
    }
}
