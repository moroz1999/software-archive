package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class EventDatesReversedException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public EventDatesReversedException() {
        super("event.dates-reversed", "The end of an event cannot precede its start.", "endDate");
    }
}
