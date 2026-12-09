package com.archive.backend.hardware.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record PlatformDto(@Schema(ref = "Platform") String code, String name) {}
