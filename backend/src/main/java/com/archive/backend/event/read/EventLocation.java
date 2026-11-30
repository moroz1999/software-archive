package com.archive.backend.event.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record EventLocation(
        @Nullable UUID countryId,
        @Nullable String country,
        @Nullable UUID cityId,
        @Nullable String city,
        boolean primary) {}
