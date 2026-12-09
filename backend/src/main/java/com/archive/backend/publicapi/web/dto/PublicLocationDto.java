package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** Where an author or an event is: a country, a city of it, or both. */
@Schema(name = "Location")
public record PublicLocationDto(
        @Nullable PublicCountryDto country, @Nullable PublicCityDto city, boolean primary) {}
