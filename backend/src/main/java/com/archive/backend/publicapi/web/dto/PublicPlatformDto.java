package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/** The platform of software, named in every language. */
@Schema(name = "PlatformOfSoftware")
public record PublicPlatformDto(
        @Schema(ref = "Platform") String code,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names) {}
