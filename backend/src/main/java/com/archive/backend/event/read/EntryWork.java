package com.archive.backend.event.read;

import java.util.UUID;

/** The work of an entry under its current title, with the name of its platform. */
public record EntryWork(UUID id, String title, String platform) {}
