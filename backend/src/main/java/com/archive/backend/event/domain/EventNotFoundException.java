package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.error.NotFoundException;

public class EventNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public EventNotFoundException() {
        super("event.not-found", "Event not found.");
    }
}
