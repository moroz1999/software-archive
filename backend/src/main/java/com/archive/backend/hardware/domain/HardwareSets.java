package com.archive.backend.hardware.domain;

import java.util.Set;

/**
 * Builds hardware sets, checking every item against the reference book: it must belong to the platform.
 */
public class HardwareSets {

    private final HardwareCatalog catalog;

    public HardwareSets(HardwareCatalog catalog) {
        this.catalog = catalog;
    }

    public HardwareSet of(Platform platform, Set<HardwareCode> codes) {
        if (!catalog.allOnPlatform(codes, platform)) {
            throw new HardwareUnknownException();
        }
        return new HardwareSet(platform, codes);
    }
}
