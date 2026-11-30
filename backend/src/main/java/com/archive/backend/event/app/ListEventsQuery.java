package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventOrder;
import com.archive.backend.shared.domain.Language;
import java.time.Year;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;

/** A page of the event catalog: of a year and a kind, if given. */
public record ListEventsQuery(
        @Nullable Year year, @Nullable EventKind kind, EventOrder order, Pageable pageable, Language language) {

    public static final int PAGE_SIZE = 50;
}
