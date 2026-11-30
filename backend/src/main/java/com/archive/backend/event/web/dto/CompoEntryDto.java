package com.archive.backend.event.web.dto;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One entry of the results; the platform is the name of the work's. */
public record CompoEntryDto(
        UUID id,
        @Nullable Integer place,
        SoftwareDto software,
        @Nullable String notes) {

    public record SoftwareDto(UUID id, String title, String platform) {}
}
