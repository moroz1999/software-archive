package com.archive.backend.software.web.dto;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record ReleaseFileDto(
        UUID id,
        String name,
        @Nullable Long size,
        boolean directory,
        boolean executable,
        boolean unreadable,
        List<ReleaseFileDto> children) {}
