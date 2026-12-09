package com.archive.backend.software.web;

import com.archive.backend.shared.domain.Language;
import com.archive.backend.software.app.CreateSoftwareHandler;
import com.archive.backend.software.app.DeleteSoftwareCommand;
import com.archive.backend.software.app.DeleteSoftwareHandler;
import com.archive.backend.software.app.GetSoftwareHandler;
import com.archive.backend.software.app.GetSoftwareQuery;
import com.archive.backend.software.app.ListCompilationProgramsHandler;
import com.archive.backend.software.app.ListCompilationProgramsQuery;
import com.archive.backend.software.app.ListLatestSoftwareHandler;
import com.archive.backend.software.app.ListLatestSoftwareQuery;
import com.archive.backend.software.app.ListSoftwareReleasesHandler;
import com.archive.backend.software.app.ListSoftwareReleasesQuery;
import com.archive.backend.software.app.LookupSoftwareTitlesHandler;
import com.archive.backend.software.app.LookupSoftwareTitlesQuery;
import com.archive.backend.software.app.UpdateSoftwareHandler;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareReferencePhrase;
import com.archive.backend.software.web.dto.SoftwareCreatedDto;
import com.archive.backend.software.web.dto.SoftwareDetailsDto;
import com.archive.backend.software.web.dto.SoftwareLinkDto;
import com.archive.backend.software.web.dto.SoftwareListItemDto;
import com.archive.backend.software.web.dto.SoftwareReleaseDto;
import com.archive.backend.software.web.dto.SoftwareRequestDto;
import com.archive.backend.software.web.mapper.SoftwareWebMapper;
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

@RestController
@RequestMapping("/api/software")
@RequiredArgsConstructor
public class SoftwareController {

    private final ListLatestSoftwareHandler latestHandler;
    private final GetSoftwareHandler getHandler;
    private final ListSoftwareReleasesHandler releasesHandler;
    private final ListCompilationProgramsHandler compilationProgramsHandler;
    private final LookupSoftwareTitlesHandler lookupHandler;
    private final CreateSoftwareHandler createHandler;
    private final UpdateSoftwareHandler updateHandler;
    private final DeleteSoftwareHandler deleteHandler;
    private final SoftwareWebMapper webMapper;

    /**
     * The most recently added software; only the page size is taken from the request.
     */
    @GetMapping("/latest")
    public Page<SoftwareListItemDto> latest(
            @RequestParam(required = false) @Parameter(schema = @Schema(ref = "Platform")) @Nullable String platform,
            @PageableDefault(size = ListLatestSoftwareQuery.PAGE_SIZE) Pageable pageable) {
        return latestHandler.handle(webMapper.toLatestQuery(platform, pageable)).map(webMapper::toListItem);
    }

    @GetMapping("/{id}")
    public SoftwareDetailsDto get(Actor actor, @PathVariable UUID id, Language language) {
        return webMapper.toDetails(getHandler.handle(new GetSoftwareQuery(actor, new SoftwareId(id), language)));
    }

    @GetMapping("/lookup")
    public SoftwareLinkDto.Lookup lookup(@RequestParam(defaultValue = "") String query, Language language) {
        return new SoftwareLinkDto.Lookup(webMapper.toFoundDtos(
                lookupHandler.handle(new LookupSoftwareTitlesQuery(new SoftwareReferencePhrase(query), language))));
    }

    /**
     * The releases of the software, each with the hardware it shows.
     */
    @GetMapping("/{id}/releases")
    public List<SoftwareReleaseDto> releases(Actor actor, @PathVariable UUID id, Language language) {
        return webMapper.toReleases(
                id, releasesHandler.handle(new ListSoftwareReleasesQuery(actor, new SoftwareId(id), language)));
    }

    @GetMapping("/{id}/compilation-items")
    public List<SoftwareListItemDto> compilationPrograms(@PathVariable UUID id) {
        return compilationProgramsHandler.handle(new ListCompilationProgramsQuery(new SoftwareId(id))).stream()
                .map(webMapper::toListItem)
                .toList();
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ResponseEntity<SoftwareCreatedDto> create(Actor actor, @RequestBody SoftwareRequestDto request) {
        SoftwareId id = createHandler.handle(webMapper.toCreate(actor, request));
        return ResponseEntity.created(URI.create("/api/software/" + id.value())).body(webMapper.toCreated(id));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(Actor actor, @PathVariable UUID id, @RequestBody SoftwareRequestDto request) {
        updateHandler.handle(webMapper.toUpdate(actor, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Actor actor, @PathVariable UUID id) {
        deleteHandler.handle(new DeleteSoftwareCommand(actor, new SoftwareId(id)));
    }
}
