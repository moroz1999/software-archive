package com.archive.backend.publicapi.read;

import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Where an author or an event is located: a country, a city of it, or both, the country of a city given alone being
 * its own; names in every language they have.
 */
public record Location(@Nullable Country country, @Nullable City city, boolean primary) {

    public record Country(UUID id, @Nullable String code, Map<String, String> names) {}

    public record City(UUID id, Map<String, String> names) {}
}
