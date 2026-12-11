package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.UUID;

/** A person, a group or a label in its list: under its main name, with when it was added. */
public record ListedAuthor(UUID id, String name, Instant addedAt, Instant modifiedAt) {}
