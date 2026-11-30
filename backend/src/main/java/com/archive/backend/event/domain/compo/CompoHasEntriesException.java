package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class CompoHasEntriesException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public CompoHasEntriesException() {
        super("compo.has-entries", "Only a compo without entries is deleted.");
    }
}
