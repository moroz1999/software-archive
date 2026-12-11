package com.archive.backend.event.domain;

import static com.archive.backend.journal.JournalTesting.NOW;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.geo.domain.CountryId;
import com.archive.backend.geo.domain.Location;
import com.archive.backend.geo.domain.Locations;
import com.archive.backend.geo.domain.Place;
import com.archive.backend.shared.domain.error.BusinessException;
import com.archive.backend.user.domain.Actor;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventTest {

    private static final EventId ID = new EventId(UUID.fromString("00000000-0000-0000-00e0-000000000001"));
    private static final Locations IN_FINLAND = new Locations(List.of(new Location(
            Place.restore(new CountryId(UUID.fromString("00000000-0000-0000-0002-000000000006")), null), true)));
    private static final Locations NOWHERE = new Locations(List.of());

    private static Event event(EventFormat format, Locations locations) {
        return new Event(
                ID, new EventTitle("CC"), EventKind.DEMOPARTY, format, EventDates.UNKNOWN, null, null, locations, NOW);
    }

    private static String codeOf(Throwable error) {
        return ((BusinessException) error).code();
    }

    @Test
    void anOnlineEventHasNoLocations() {
        assertThatThrownBy(() -> event(EventFormat.ONLINE, IN_FINLAND))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.online-has-locations"));
        Event physical = event(EventFormat.PHYSICAL, IN_FINLAND);

        assertThatThrownBy(() -> physical.edit(
                        physical.getTitle(),
                        EventKind.DEMOPARTY,
                        EventFormat.ONLINE,
                        EventDates.UNKNOWN,
                        null,
                        null,
                        IN_FINLAND,
                        NOW))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.online-has-locations"));
        assertThat(physical.getLocations()).isEqualTo(IN_FINLAND);
    }

    @Test
    void aPhysicalEventOrOneOfUnknownFormatMayHaveNoVenue() {
        assertThatCode(() -> event(EventFormat.PHYSICAL, NOWHERE)).doesNotThrowAnyException();
        assertThat(new Event(
                                ID,
                                new EventTitle("CC"),
                                EventKind.DEMOPARTY,
                                null,
                                EventDates.UNKNOWN,
                                null,
                                null,
                                IN_FINLAND,
                                NOW)
                        .getLocations())
                .isEqualTo(IN_FINLAND);
    }

    @Test
    void datesKeepThePrecisionOfTheSource() {
        LocalDate day = LocalDate.parse("1997-05-03");

        assertThat(new EventDates(day, day, null).end()).isEqualTo(day);
        assertThat(new EventDates(null, null, Year.of(1995)).year()).isEqualTo(Year.of(1995));
        assertThat(new EventDates(null, LocalDate.parse("2000-01-02"), Year.of(1999)).year())
                .isEqualTo(Year.of(1999));
    }

    @Test
    void anEndNeverPrecedesTheStartNorTheDocumentedYear() {
        assertThatThrownBy(() -> new EventDates(LocalDate.parse("2024-08-04"), LocalDate.parse("2024-08-02"), null))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.dates-reversed"));
        assertThatThrownBy(() -> new EventDates(null, LocalDate.parse("1999-12-31"), Year.of(2000)))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.dates-reversed"));
    }

    @Test
    void aYearApartIsKeptOnlyWhileTheStartIsUnknown() {
        assertThatThrownBy(() -> new EventDates(LocalDate.parse("2024-08-02"), null, Year.of(2024)))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.year-with-start-date"));
    }

    @Test
    void aWebsiteIsAnAbsoluteHttpAddress() {
        assertThat(new EventWebsite("https://cc.org/").value()).isEqualTo("https://cc.org/");
        assertThat(new EventWebsite("HTTP://cc.org").value()).isEqualTo("HTTP://cc.org");
        for (String invalid : List.of("cc.org", "ftp://cc.org", "/party", "https://")) {
            assertThatThrownBy(() -> new EventWebsite(invalid))
                    .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.website-invalid"));
        }
    }

    @Test
    void onlyAnEventWithoutComposIsDeleted() {
        Event event = event(EventFormat.PHYSICAL, NOWHERE);

        assertThatThrownBy(() -> event.delete(id -> true))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("event.has-compos"));
        assertThatCode(() -> event.delete(id -> false)).doesNotThrowAnyException();
    }

    @Test
    void eventsAreKeptByAdministratorsOnly() {
        assertThatCode(() -> Event.requireKeptBy(ADMIN)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Event.requireKeptBy(MEMBER)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> Event.requireKeptBy(Actor.anonymous())).isInstanceOf(BusinessException.class);
    }
}
