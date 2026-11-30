package com.archive.backend.event.read;

import com.archive.backend.software.read.SoftwareSummary;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An entry of a compo with its work as the card of a list shows it. */
public record EventCompoEntry(
        UUID id, @Nullable Integer place, @Nullable String notes, SoftwareSummary software) {}
