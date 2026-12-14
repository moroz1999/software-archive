package com.archive.backend.software.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/** A manual of software: the name of its original file, its format, its size and where it is downloaded. */
public record ManualDto(
        UUID id,
        String fileName,
        @Schema(ref = "ManualFormat") String format,
        long size,
        String url) {}
