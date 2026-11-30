package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.time.LocalDate;
import java.time.Year;
import org.jspecify.annotations.Nullable;

/**
 * The dates of an event as precisely as the source gives them: a start, an end, both (one day when they are equal) or
 * none. A year of the start documented apart is kept only while the start date is unknown. A known end never precedes
 * the start, nor that year.
 */
@ValueObject
public record EventDates(
        @Nullable LocalDate start,
        @Nullable LocalDate end,
        @Nullable Year year) {

    public static final EventDates UNKNOWN = new EventDates(null, null, null);

    public EventDates {
        if (year != null && start != null) {
            throw new EventYearWithStartDateException();
        }
        if (end != null && start != null && end.isBefore(start)) {
            throw new EventDatesReversedException();
        }
        if (end != null && year != null && end.getYear() < year.getValue()) {
            throw new EventDatesReversedException();
        }
    }
}
