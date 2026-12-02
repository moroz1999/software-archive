package com.archive.backend.software.read;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReleaseFileReadRepository {

    /** The files of a release of the software; nothing for an unknown software or release. */
    Optional<ReleaseFiles> find(UUID softwareId, UUID releaseId);

    /** The way from the release file, the first step, down to the file; empty for a file the release does not have. */
    List<ReleaseFileStep> findWay(UUID releaseId, UUID fileId);
}
