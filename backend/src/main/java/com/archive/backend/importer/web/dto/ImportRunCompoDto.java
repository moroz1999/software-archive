package com.archive.backend.importer.web.dto;

import java.util.UUID;

/** As {@code ImportRunCompoEntry} of the report. */
public record ImportRunCompoDto(UUID event, UUID id, String title, String eventTitle, boolean exists) {}
