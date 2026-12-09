package com.archive.backend.publicapi.read;

import java.util.UUID;

/** A picture of software or of a release: its gallery, the code of its format, the name and size of its file. */
public record Picture(UUID id, String gallery, String format, String fileName, long size) {}
