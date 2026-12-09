package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** Software under its title. */
@Schema(name = "SoftwareReference")
public record PublicSoftwareReferenceDto(UUID id, String title) {}
