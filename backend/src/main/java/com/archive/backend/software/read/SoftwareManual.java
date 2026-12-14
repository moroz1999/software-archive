package com.archive.backend.software.read;

import java.util.UUID;

/** A manual of software as its list shows it: the name of its original file, its format and its size. */
public record SoftwareManual(UUID id, String fileName, String format, long size) {}
