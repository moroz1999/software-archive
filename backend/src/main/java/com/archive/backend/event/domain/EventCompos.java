package com.archive.backend.event.domain;

/** Whether an event still holds compos: one that does is not deleted. */
public interface EventCompos {

    boolean anyIn(EventId event);
}
