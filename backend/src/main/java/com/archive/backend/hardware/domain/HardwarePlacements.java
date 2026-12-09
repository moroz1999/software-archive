package com.archive.backend.hardware.domain;

/** Builds placements of hardware, checking the group against the reference book. */
public class HardwarePlacements {

    private final HardwareCatalog catalog;

    public HardwarePlacements(HardwareCatalog catalog) {
        this.catalog = catalog;
    }

    public HardwarePlacement of(HardwareGroupCode group, HardwarePlatforms platforms) {
        if (!catalog.groupExists(group)) {
            throw new HardwareGroupUnknownException();
        }
        return new HardwarePlacement(group, platforms);
    }
}
