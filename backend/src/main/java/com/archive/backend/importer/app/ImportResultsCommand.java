package com.archive.backend.importer.app;

import com.archive.backend.importer.domain.source.SourceProgram;
import com.archive.backend.software.domain.SoftwareId;

/** The results the source tells of a program, for the software it became. */
public record ImportResultsCommand(SourceProgram program, SoftwareId software) {}
