package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class SoftwareHasCompoEntriesException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public SoftwareHasCompoEntriesException() {
        super("software.has-compo-entries", "Software with competition results is not deleted.");
    }
}
