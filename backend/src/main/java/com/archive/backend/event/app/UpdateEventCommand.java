package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventDates;
import com.archive.backend.event.domain.EventDescription;
import com.archive.backend.event.domain.EventFormat;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.EventWebsite;
import com.archive.backend.geo.domain.LocationDraft;
import com.archive.backend.user.domain.Actor;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Every detail of an event replaced, the format and the locations together. */
public record UpdateEventCommand(
        Actor actor,
        EventId id,
        EventTitle title,
        EventKind kind,
        @Nullable EventFormat format,
        EventDates dates,
        @Nullable EventDescription description,
        @Nullable EventWebsite website,
        List<LocationDraft> locations) {}
