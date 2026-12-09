package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A person, a group or a label under its main name. */
@Schema(name = "Reference")
public record PublicReferenceDto(UUID id, String name) {}
