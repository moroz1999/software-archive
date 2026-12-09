package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A work in a compo with its place, none for an unplaced one. */
@Schema(name = "CompoEntry")
public record PublicCompoEntryDto(
        UUID id, @Nullable Integer place, @Nullable String notes, PublicSoftwareReferenceDto software) {}
