package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.shared.domain.Language;
import org.springframework.data.domain.Pageable;

/** A page of the results of a compo, only under its own event. */
public record ListCompoResultsQuery(EventId event, CompoId compo, Pageable pageable, Language language) {

    public static final int PAGE_SIZE = 100;
}
