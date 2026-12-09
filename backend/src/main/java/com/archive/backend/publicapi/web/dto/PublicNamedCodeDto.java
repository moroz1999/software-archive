package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/** A platform or hardware by its code, named in every language. */
@Schema(name = "NamedCode")
public record PublicNamedCodeDto(
        String code,

        @Schema(description = "The name in every language it has, by the codes of the languages")
        Map<String, String> names) {}
