package com.archive.backend.event.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Where an event took place: its country, given or the one of its city, and its city. */
public record EventPlace(
        @Nullable UUID countryId,
        @Nullable String country,
        @Nullable UUID cityId,
        @Nullable String city) {}
