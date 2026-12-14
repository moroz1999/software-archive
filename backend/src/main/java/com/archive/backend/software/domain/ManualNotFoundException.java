package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.NotFoundException;

public class ManualNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public ManualNotFoundException() {
        super("manual.not-found", "Manual not found.");
    }
}
