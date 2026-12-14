package com.archive.backend.software.read;

import java.util.Optional;
import java.util.UUID;

/** The stored files of manuals, to be downloaded. */
public interface ManualFileSource {

    /** The file of the manual; none when there is no such manual or its file is gone. */
    Optional<ManualFile> find(UUID manualId);
}
