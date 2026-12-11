package com.archive.backend.publicapi.web;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.publicapi.app.GetPublicReleaseHandler;
import com.archive.backend.publicapi.app.GetPublicReleaseQuery;
import com.archive.backend.publicapi.app.GetPublicSoftwareHandler;
import com.archive.backend.publicapi.app.GetPublicSoftwareQuery;
import com.archive.backend.publicapi.app.ListPublicReleasesHandler;
import com.archive.backend.publicapi.app.ListPublicReleasesQuery;
import com.archive.backend.publicapi.app.ListPublicSoftwareHandler;
import com.archive.backend.publicapi.app.ListPublicSoftwareQuery;
import com.archive.backend.publicapi.domain.PublicPage;
import com.archive.backend.publicapi.web.dto.PublicReleaseDto;
import com.archive.backend.publicapi.web.dto.PublicReleaseItemDto;
import com.archive.backend.publicapi.web.dto.PublicSoftwareDto;
import com.archive.backend.publicapi.web.dto.PublicSoftwareItemDto;
import com.archive.backend.publicapi.web.mapper.PublicWebMapper;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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

/**
 * Software and its releases for any outside reader (docs/features/public-api.md).
 */
@RestController
@RequestMapping(PublicApi.ROOT)
@RequiredArgsConstructor
public class PublicSoftwareController {

    private final ListPublicSoftwareHandler listSoftware;
    private final GetPublicSoftwareHandler getSoftware;
    private final ListPublicReleasesHandler listReleases;
    private final GetPublicReleaseHandler getRelease;
    private final PublicWebMapper mapper;

    @Operation(summary = "All software, in the order of ids, only of a platform when one is given")
    @GetMapping("/software")
    public Page<PublicSoftwareItemDto> listSoftware(
            @Parameter(description = "The code of a platform", schema = @Schema(ref = "Platform"))
                    @RequestParam(required = false)
                    @Nullable
                    String platform,
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listSoftware
                .handle(new ListPublicSoftwareQuery(platform(platform), modifiedSince, new PublicPage(page, size)))
                .map(mapper::toSoftwareItem);
    }

    @Operation(summary = "One software")
    @GetMapping("/software/{id}")
    public PublicSoftwareDto getSoftware(@PathVariable UUID id) {
        return mapper.toSoftware(getSoftware.handle(new GetPublicSoftwareQuery(new SoftwareId(id))));
    }

    @Operation(summary = "All releases, in the order of ids, only of a software or of a platform when one is given")
    @GetMapping("/releases")
    public Page<PublicReleaseItemDto> listReleases(
            @Parameter(description = "The id of a software") @RequestParam(required = false) @Nullable UUID software,
            @Parameter(description = "The code of a platform", schema = @Schema(ref = "Platform"))
                    @RequestParam(required = false)
                    @Nullable
                    String platform,
            @Parameter(description = "Only the entries changed at this moment or later, as 2024-01-01T00:00:00Z")
                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    @Nullable
                    Instant modifiedSince,
            @Parameter(description = "The number of the page, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Entries on a page, at most 100")
                    @RequestParam(defaultValue = "" + PublicPage.DEFAULT_SIZE)
                    int size) {
        return listReleases
                .handle(new ListPublicReleasesQuery(
                        software == null ? null : new SoftwareId(software),
                        platform(platform),
                        modifiedSince,
                        new PublicPage(page, size)))
                .map(mapper::toReleaseItem);
    }

    @Operation(summary = "One release, with the files of its archive")
    @GetMapping("/releases/{id}")
    public PublicReleaseDto getRelease(@PathVariable UUID id) {
        return mapper.toRelease(getRelease.handle(new GetPublicReleaseQuery(new ReleaseId(id))));
    }

    private static @Nullable Platform platform(@Nullable String code) {
        return code == null ? null : Platform.fromCode(code);
    }
}
