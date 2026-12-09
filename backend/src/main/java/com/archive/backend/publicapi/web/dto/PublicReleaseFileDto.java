package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A file or a directory in the archive of a release; only a file has a digest and contents. */
@Schema(name = "ReleaseFile")
public record PublicReleaseFileDto(
        UUID id,
        String name,
        boolean directory,
        boolean executable,

        @Schema(description = "An archive that could not be read: it has no children")
        boolean unreadable,

        @Nullable String md5,

        @Schema(description = "Where to download the file, unpacked, from the root of the site") @Nullable
        String contentUrl,

        List<PublicReleaseFileDto> children) {}
