package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.EventId;

/** Whether an event is in the archive; it stays there while its new compo is being stored. */
public interface ArchivedEvents {

    boolean holds(EventId event);
}
