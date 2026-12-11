package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/** A person, a group or a label in its list, under its main name. */
@Schema(name = "AuthorItem")
public record PublicAuthorItemDto(UUID id, String name, Instant addedAt, Instant modifiedAt) {}
