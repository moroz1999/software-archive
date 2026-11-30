package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.error.InvalidValueException;

/** A year apart is kept only while the start date is unknown: the form never sends both. */
public class EventYearWithStartDateException extends InvalidValueException {

    private static final long serialVersionUID = 1L;

    public EventYearWithStartDateException() {
        super("event.year-with-start-date", "A year is kept apart only while the start date is unknown.");
    }
}
