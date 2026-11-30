package com.archive.backend.event.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The header of a compo page, with its event; whether the reader may change the compo and its results. */
public record CompoDetails(
        UUID id,
        String title,
        @Nullable String type,
        @Nullable String resultsUrl,
        EventLink event,
        boolean canChange) {}
