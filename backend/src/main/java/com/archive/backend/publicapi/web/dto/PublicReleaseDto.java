package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about a release. */
@Schema(name = "Release")
public record PublicReleaseDto(
        UUID id,
        PublicSoftwareReferenceDto software,

        @Schema(description = "Its own title; none when it goes under the title of its software") @Nullable
        String title,

        @Nullable String version,
        @Schema(ref = "ReleaseType") String type,

        @Schema(description = "As written: a year (1987) or a day (1987-05-03)") @Nullable
        String releaseDate,

        @Nullable String description,

        @Schema(description = "Its own hardware, beside the hardware of its software")
        List<PublicNamedCodeDto> hardware,

        List<PublicCreditDto> credits,
        List<PublicPictureDto> pictures,
        @Nullable PublicArchiveDto archive,

        @Schema(description = "The files of the archive; none without an archive or while it waits for parsing")
        @Nullable
        PublicReleaseFileDto files,

        Instant addedAt,
        Instant modifiedAt) {}
