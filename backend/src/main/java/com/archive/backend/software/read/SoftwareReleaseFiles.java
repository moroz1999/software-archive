package com.archive.backend.software.read;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface SoftwareReleaseFiles {

    /** The files, without directories, of every parsed release of the software, by release, in the order of its tree. */
    Map<UUID, List<StoredReleaseFile>> findOfSoftware(UUID softwareId);
}
