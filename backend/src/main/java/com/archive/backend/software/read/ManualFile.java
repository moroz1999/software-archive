package com.archive.backend.software.read;

import java.nio.file.Path;

/** The stored file of a manual, with the name it is downloaded under and its format code. */
public record ManualFile(Path path, String fileName, String format) {}
