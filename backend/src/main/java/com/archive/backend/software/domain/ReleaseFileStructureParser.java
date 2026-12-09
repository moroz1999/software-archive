package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.Platform;

/** Builds the tree rooted at one uploaded release file. */
public interface ReleaseFileStructureParser {

    ReleaseFile parse(Platform platform, ReleaseArchiveUpload upload);
}
