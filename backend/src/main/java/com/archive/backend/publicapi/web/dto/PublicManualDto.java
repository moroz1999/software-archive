package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A manual or an instruction of software, a file of its own: where to download it as it was uploaded. */
@Schema(name = "Manual")
public record PublicManualDto(
        UUID id,
        @Schema(ref = "ManualFormat") String format,
        String fileName,
        long size,

        @Schema(description = "The address of the file as it was uploaded, from the root of the site")
        String url) {}
