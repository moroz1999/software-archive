package com.archive.backend.event.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One entry of the results of a compo: its place, if recorded, the work and the notes. */
public record CompoResult(
        UUID id,
        @Nullable Integer place,
        EntryWork software,
        @Nullable String notes) {}
