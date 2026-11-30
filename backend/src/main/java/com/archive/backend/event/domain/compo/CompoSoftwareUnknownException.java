package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class CompoSoftwareUnknownException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public CompoSoftwareUnknownException() {
        super("compo.software-unknown", "The work is not in the archive.", "software");
    }
}
