package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A compo of an event with its results. */
@Schema(name = "Compo")
public record PublicCompoDto(
        UUID id,
        String title,
        @Schema(ref = "CompoType") @Nullable String type,
        @Nullable String resultsUrl,
        List<PublicCompoEntryDto> entries) {}
