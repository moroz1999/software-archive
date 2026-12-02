package com.archive.backend.software.read;

import java.util.UUID;

/** A file of a release by its id and name in the parsed tree. */
public record StoredReleaseFile(UUID id, String name) {}
