package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A picture: where to download it as shown on the site and as it was uploaded. */
@Schema(name = "Picture")
public record PublicPictureDto(
        UUID id,
        @Schema(ref = "Gallery") String gallery,
        @Schema(ref = "ScreenshotFormat") String format,
        String fileName,
        long size,

        @Schema(description = "The address of the picture as shown, from the root of the site")
        String url,

        @Schema(description = "The address of the file as it was uploaded, from the root of the site")
        String originalUrl) {}
