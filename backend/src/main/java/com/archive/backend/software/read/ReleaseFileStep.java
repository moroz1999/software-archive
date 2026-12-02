package com.archive.backend.software.read;

/** One step of the way from the release file down to a file in it: a directory, an archive or the file itself. */
public record ReleaseFileStep(String name, boolean directory) {}
