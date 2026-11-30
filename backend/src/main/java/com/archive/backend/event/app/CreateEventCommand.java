package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventDates;
import com.archive.backend.event.domain.EventDescription;
import com.archive.backend.event.domain.EventFormat;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.EventWebsite;
import com.archive.backend.geo.domain.LocationDraft;
import com.archive.backend.user.domain.Actor;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** A new event with its details and locations. */
public record CreateEventCommand(
        Actor actor,
        EventTitle title,
        EventKind kind,
        @Nullable EventFormat format,
        EventDates dates,
        @Nullable EventDescription description,
        @Nullable EventWebsite website,
        List<LocationDraft> locations) {}
