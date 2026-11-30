package com.archive.backend.event.web.dto;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Body of entering a work in a compo. */
public record CompoEntryRequestDto(
        @Nullable UUID software,
        @Nullable Integer place,
        @Nullable String notes) {}
