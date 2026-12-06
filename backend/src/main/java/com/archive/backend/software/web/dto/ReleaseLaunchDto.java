package com.archive.backend.software.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** How a release is started in the emulator: the machine and every file that starts it, in the order of the tree. */
public record ReleaseLaunchDto(
        @Schema(ref = "EmulatorMachine") String machine, List<LaunchFileDto> files) {

    /** A file by its id in the file structure of the release, with the files beside it that the program may load. */
    public record LaunchFileDto(UUID id, String name, List<CompanionDto> companions) {}

    public record CompanionDto(UUID id, String name) {}
}
