package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** The person or the group a label belongs to. */
@Schema(name = "LabelOwner")
public record PublicLabelOwnerDto(
        @Schema(allowableValues = {"person", "group"}) String type, UUID id, String name) {}
