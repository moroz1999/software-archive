package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** The downloadable archive of a release. */
@Schema(name = "Archive")
public record PublicArchiveDto(
        String fileName,
        long size,

        @Schema(description = "Where to download it, from the root of the site")
        String url) {}
