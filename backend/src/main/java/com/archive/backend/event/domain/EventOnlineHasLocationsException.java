package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class EventOnlineHasLocationsException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public EventOnlineHasLocationsException() {
        super("event.online-has-locations", "An online event has no locations.", "locations");
    }
}
