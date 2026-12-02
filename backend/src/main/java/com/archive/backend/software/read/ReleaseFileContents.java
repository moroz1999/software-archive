package com.archive.backend.software.read;

import java.nio.file.Path;
import java.util.List;

public interface ReleaseFileContents {

    /**
     * The bytes of the file the way leads to, unpacked from every archive on it; a way of one step is the release file
     * itself, given as it is.
     */
    byte[] read(Path releaseFile, List<ReleaseFileStep> way);
}
