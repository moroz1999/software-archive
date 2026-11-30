package com.archive.backend.event.read;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record ParticipationEvent(
        UUID id,
        String title,
        @Nullable LocalDate startDate,
        @Nullable LocalDate endDate,
        @Nullable Integer year) {}
