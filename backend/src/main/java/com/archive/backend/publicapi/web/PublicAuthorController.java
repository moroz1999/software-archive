package com.archive.backend.publicapi.web;

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.publicapi.app.GetPublicGroupHandler;
import com.archive.backend.publicapi.app.GetPublicGroupQuery;
import com.archive.backend.publicapi.app.GetPublicLabelHandler;
import com.archive.backend.publicapi.app.GetPublicLabelQuery;
import com.archive.backend.publicapi.app.GetPublicPersonHandler;
import com.archive.backend.publicapi.app.GetPublicPersonQuery;
import com.archive.backend.publicapi.app.ListPublicGroupsHandler;
import com.archive.backend.publicapi.app.ListPublicGroupsQuery;
import com.archive.backend.publicapi.app.ListPublicLabelsHandler;
import com.archive.backend.publicapi.app.ListPublicLabelsQuery;
import com.archive.backend.publicapi.app.ListPublicPeopleHandler;
import com.archive.backend.publicapi.app.ListPublicPeopleQuery;
import com.archive.backend.publicapi.domain.PublicPage;
import com.archive.backend.publicapi.web.dto.PublicAuthorItemDto;
import com.archive.backend.publicapi.web.dto.PublicGroupDto;
import com.archive.backend.publicapi.web.dto.PublicLabelDto;
import com.archive.backend.publicapi.web.dto.PublicPersonDto;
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

/** People, groups and labels for any outside reader (docs/features/public-api.md). */
@RestController
@RequestMapping(PublicApi.ROOT)
@RequiredArgsConstructor
public class PublicAuthorController {

    private final ListPublicPeopleHandler listPeople;
    private final GetPublicPersonHandler getPerson;
    private final ListPublicGroupsHandler listGroups;
    private final GetPublicGroupHandler getGroup;
    private final ListPublicLabelsHandler listLabels;
    private final GetPublicLabelHandler getLabel;
    private final PublicWebMapper mapper;

    @Operation(summary = "All people, in the order of ids, under their main names")
    @GetMapping("/people")
    public Page<PublicAuthorItemDto> listPeople(
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listPeople
                .handle(new ListPublicPeopleQuery(modifiedSince, new PublicPage(page, size)))
                .map(mapper::toAuthorItem);
    }

    @Operation(summary = "One person")
    @GetMapping("/people/{id}")
    public PublicPersonDto getPerson(@PathVariable UUID id) {
        return mapper.toPerson(getPerson.handle(new GetPublicPersonQuery(new AuthorId(id))));
    }

    @Operation(summary = "All groups, in the order of ids")
    @GetMapping("/groups")
    public Page<PublicAuthorItemDto> listGroups(
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listGroups
                .handle(new ListPublicGroupsQuery(modifiedSince, new PublicPage(page, size)))
                .map(mapper::toAuthorItem);
    }

    @Operation(summary = "One group")
    @GetMapping("/groups/{id}")
    public PublicGroupDto getGroup(@PathVariable UUID id) {
        return mapper.toGroup(getGroup.handle(new GetPublicGroupQuery(new GroupId(id))));
    }

    @Operation(summary = "All labels, in the order of ids")
    @GetMapping("/labels")
    public Page<PublicAuthorItemDto> listLabels(
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listLabels
                .handle(new ListPublicLabelsQuery(modifiedSince, new PublicPage(page, size)))
                .map(mapper::toAuthorItem);
    }

    @Operation(summary = "One label")
    @GetMapping("/labels/{id}")
    public PublicLabelDto getLabel(@PathVariable UUID id) {
        return mapper.toLabel(getLabel.handle(new GetPublicLabelQuery(new LabelId(id))));
    }
}
