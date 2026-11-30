package com.archive.backend.software.web.dto;

import java.util.List;
import java.util.UUID;

public record SoftwareLinkDto(UUID id, String title) {

    /** Software found by its title, each with the name of its platform. */
    public record Lookup(List<FoundDto> items) {}

    public record FoundDto(UUID id, String title, String platform) {}
}
