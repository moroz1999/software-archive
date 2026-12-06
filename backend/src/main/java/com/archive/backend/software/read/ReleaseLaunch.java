package com.archive.backend.software.read;

import java.util.List;
import java.util.UUID;

/** How a release is started in the emulator: the machine and every file that starts it, in the order of the tree. */
public record ReleaseLaunch(String machine, List<LaunchFile> files) {

    /** A file that starts the release, with the files beside it that the program may load. */
    public record LaunchFile(UUID id, String name, List<Companion> companions) {}

    public record Companion(UUID id, String name) {}
}
