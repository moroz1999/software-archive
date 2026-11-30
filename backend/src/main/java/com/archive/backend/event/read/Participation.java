package com.archive.backend.event.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A work in one compo: its place, if recorded, and the notes. */
public record Participation(
        UUID id,
        CompoLink compo,
        @Nullable Integer place,
        @Nullable String notes) {}
