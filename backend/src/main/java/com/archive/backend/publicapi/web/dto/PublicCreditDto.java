package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** Someone credited on software or a release, with the codes of their roles. */
@Schema(name = "Credit")
public record PublicCreditDto(
        @Schema(allowableValues = {"person", "group", "label"})
        String type,

        UUID id,
        String name,
        @ArraySchema(schema = @Schema(ref = "CreditRole")) List<String> roles) {}
