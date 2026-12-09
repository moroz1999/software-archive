package com.archive.backend.publicapi.read;

import java.util.Map;
import java.util.UUID;

/** A category another entry refers to, with its title in every language it has. */
public record CategoryReference(UUID id, Map<String, String> names) {}
