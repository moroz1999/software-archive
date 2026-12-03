package com.archive.backend.software.read;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A file of a release in the parsed tree; {@code parent} is the directory or archive it lies in, none for the root. */
public record StoredReleaseFile(UUID id, @Nullable UUID parent, String name) {}
