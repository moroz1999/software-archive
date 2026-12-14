package com.archive.backend.publicapi.read;

import java.util.UUID;

/** A manual of software: the code of its format, the name and size of its file. */
public record Manual(UUID id, String format, String fileName, long size) {}
