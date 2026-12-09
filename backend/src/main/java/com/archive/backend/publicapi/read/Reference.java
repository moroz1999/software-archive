package com.archive.backend.publicapi.read;

import java.util.UUID;

/** A person, a group or a label another entry refers to, under its main name. */
public record Reference(UUID id, String name) {}
