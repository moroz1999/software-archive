package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.NotFoundException;

public class ReleaseFileNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public ReleaseFileNotFoundException() {
        super("release.file-not-found", "Release file not found.");
    }
}
