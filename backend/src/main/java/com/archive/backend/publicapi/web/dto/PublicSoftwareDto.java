package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about software. */
@Schema(name = "Software")
public record PublicSoftwareDto(
        UUID id,
        String title,
        List<PublicAlternativeTitleDto> alternativeTitles,

        @Schema(description = "The codes of the languages of the software")
        List<String> languages,

        @Nullable String description,
        @Nullable String instructions,

        @Schema(description = "As written: a year (1987) or a day (1987-05-03)") @Nullable
        String releaseDate,

        @Schema(ref = "PreservationStatus") String preservation,
        PublicPlatformDto platform,
        List<PublicNamedCodeDto> hardware,
        List<PublicCategoryReferenceDto> categories,
        List<PublicCreditDto> credits,
        List<PublicLinkDto> links,
        List<PublicSoftwareReferenceDto> compilationItems,
        List<PublicSoftwareReferenceDto> compilations,
        PublicLineageDto lineage,
        List<PublicOriginDto> origins,
        List<PublicPictureDto> pictures,
        List<PublicManualDto> manuals,
        List<PublicReleaseItemDto> releases,
        Instant addedAt,
        Instant modifiedAt) {}
