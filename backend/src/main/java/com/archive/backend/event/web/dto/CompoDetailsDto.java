package com.archive.backend.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CompoDetailsDto(
        UUID id,
        String title,
        @Schema(ref = "CompoType") @Nullable String type,
        @Nullable String resultsUrl,
        EventDto event,
        boolean canChange) {

    public record EventDto(UUID id, String title) {}
}
