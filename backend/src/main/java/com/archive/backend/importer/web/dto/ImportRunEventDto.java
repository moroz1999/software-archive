package com.archive.backend.importer.web.dto;

import java.util.UUID;

/** As {@code ImportRunEventEntry} of the report. */
public record ImportRunEventDto(UUID id, String title, boolean exists) {}
