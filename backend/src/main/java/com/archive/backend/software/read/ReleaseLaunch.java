package com.archive.backend.software.read;

import java.util.List;

/** How a release is started in the emulator: the machine and every file that starts it, the first choice first. */
public record ReleaseLaunch(String machine, List<StoredReleaseFile> files) {}
