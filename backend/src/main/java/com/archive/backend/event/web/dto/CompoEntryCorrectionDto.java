package com.archive.backend.event.web.dto;

import org.jspecify.annotations.Nullable;

/** Body of correcting one entry: its place and notes; the work stays. */
public record CompoEntryCorrectionDto(
        @Nullable Integer place, @Nullable String notes) {}
