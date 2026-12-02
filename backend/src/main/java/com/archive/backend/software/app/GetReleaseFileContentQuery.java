package com.archive.backend.software.app;

import com.archive.backend.software.domain.ReleaseFileId;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;

/** The bytes of one file of the parsed tree of a release. */
public record GetReleaseFileContentQuery(SoftwareId softwareId, ReleaseId releaseId, ReleaseFileId fileId) {}
