package com.archive.backend.software.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SoftwarePlatformDto(@Schema(ref = "Platform") String code, String name) {}
