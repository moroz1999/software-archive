package com.archive.backend.publicapi.read;

import java.util.Map;

/** A platform or hardware by its code, with its name in every language it has, by the codes of the languages. */
public record NamedCode(String code, Map<String, String> names) {}
