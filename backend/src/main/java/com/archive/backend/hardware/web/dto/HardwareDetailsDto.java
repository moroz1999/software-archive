package com.archive.backend.hardware.web.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;

public record HardwareDetailsDto(
        String code,
        Map<String, String> names,
        String group,
        @ArraySchema(schema = @Schema(ref = "Platform")) List<String> platforms) {}
