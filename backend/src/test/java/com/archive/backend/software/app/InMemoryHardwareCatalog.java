package com.archive.backend.software.app;

import com.archive.backend.hardware.domain.HardwareCatalog;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.HardwareGroupCode;
import com.archive.backend.hardware.domain.Platform;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Knows only the hardware it was given, each item on the platform it was given. */
class InMemoryHardwareCatalog implements HardwareCatalog {

    private final Map<Platform, Set<HardwareCode>> onPlatform = new HashMap<>();

    InMemoryHardwareCatalog on(Platform platform, HardwareCode... codes) {
        onPlatform.computeIfAbsent(platform, key -> new HashSet<>()).addAll(Set.of(codes));
        return this;
    }

    @Override
    public boolean groupExists(HardwareGroupCode group) {
        return true;
    }

    @Override
    public boolean allOnPlatform(Set<HardwareCode> codes, Platform platform) {
        return onPlatform.getOrDefault(platform, Set.of()).containsAll(codes);
    }
}
