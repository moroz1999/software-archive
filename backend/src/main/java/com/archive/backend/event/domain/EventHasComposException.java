package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class EventHasComposException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public EventHasComposException() {
        super("event.has-compos", "Only an event without compos is deleted.");
    }
}
