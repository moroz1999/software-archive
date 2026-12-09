package com.archive.backend.publicapi.read;

import java.util.UUID;

/** Software another entry refers to, under its title. */
public record SoftwareReference(UUID id, String title) {}
