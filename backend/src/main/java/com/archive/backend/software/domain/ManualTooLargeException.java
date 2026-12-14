package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class ManualTooLargeException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public ManualTooLargeException() {
        super("manual.too-large", "A manual must be at most 100 MB.", "files");
    }
}
