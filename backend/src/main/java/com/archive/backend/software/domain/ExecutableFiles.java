package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.Platform;
import java.util.Map;
import java.util.Set;

/** Which file names each platform executes directly: fixed per platform, kept here rather than edited. */
public final class ExecutableFiles {

    private static final Map<String, Set<String>> EXTENSIONS = Map.of(
            "vector", Set.of("rom", "com", "r0m", "vec", "cas"),
            "bk", Set.of("bin", "ovl", "gme"));

    private ExecutableFiles() {}

    /** The extensions, in lower case, of the files the platform executes directly. */
    public static Set<String> extensionsOf(Platform platform) {
        return EXTENSIONS.getOrDefault(platform.code(), Set.of());
    }

    public static boolean isExecutable(Platform platform, ReleaseFileName fileName) {
        String extension = fileName.extension();
        return !extension.isEmpty() && extensionsOf(platform).contains(extension);
    }
}
