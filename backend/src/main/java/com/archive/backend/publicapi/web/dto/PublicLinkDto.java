package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** A page about software elsewhere. */
@Schema(name = "Link")
public record PublicLinkDto(
        String url, @Schema(ref = "SoftwareLinkType") String type) {}
