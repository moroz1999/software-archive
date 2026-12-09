package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A label of a person; the one marked is the name they are shown by. */
@Schema(name = "PersonLabel")
public record PublicPersonLabelDto(UUID id, String name, boolean displayName) {}
