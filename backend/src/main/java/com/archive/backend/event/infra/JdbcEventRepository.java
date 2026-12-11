package com.archive.backend.event.infra;

import com.archive.backend.event.domain.Event;
import com.archive.backend.event.domain.EventCompos;
import com.archive.backend.event.domain.EventDates;
import com.archive.backend.event.domain.EventDescription;
import com.archive.backend.event.domain.EventFormat;
import com.archive.backend.event.domain.EventHasComposException;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventRepository;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.EventWebsite;
import com.archive.backend.event.domain.compo.ArchivedEvents;
import com.archive.backend.geo.domain.CityId;
import com.archive.backend.geo.domain.CountryId;
import com.archive.backend.geo.domain.Location;
import com.archive.backend.geo.domain.Locations;
import com.archive.backend.geo.domain.Place;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The events in their table, their locations among the rows of every owner of a place. Loading an event locks its row
 * until the transaction ends (docs/backend.md#repositories); a compo added meanwhile holds it with a shared lock.
 */
@Repository
@RequiredArgsConstructor
public class JdbcEventRepository implements EventRepository, EventCompos, ArchivedEvents {

    private static final String OWNER = "EVENT";

    private final JdbcClient jdbc;

    @Override
    public Optional<Event> lock(EventId id) {
        return jdbc.sql("""
                        SELECT id, name, type, format, date_start, date_end, year, description, website, modified_at
                        FROM event WHERE id = :id FOR UPDATE""")
                .param("id", id.value())
                .query((rs, row) -> toEvent(rs))
                .optional()
                .map(event -> withLocations(event, locations(id)));
    }

    private static Event toEvent(ResultSet rs) throws SQLException {
        String format = rs.getString("format");
        String description = rs.getString("description");
        String website = rs.getString("website");
        int year = rs.getInt("year");
        boolean yearKnown = !rs.wasNull();
        return new Event(
                new EventId(rs.getObject("id", UUID.class)),
                new EventTitle(rs.getString("name")),
                EventKind.of(rs.getString("type")),
                format == null ? null : EventFormat.of(format),
                new EventDates(
                        day(rs.getDate("date_start")), day(rs.getDate("date_end")), yearKnown ? Year.of(year) : null),
                description == null ? null : new EventDescription(description),
                website == null ? null : new EventWebsite(website),
                new Locations(List.of()),
                rs.getTimestamp("modified_at").toInstant());
    }

    private static Event withLocations(Event event, Locations locations) {
        return new Event(
                event.getId(),
                event.getTitle(),
                event.getKind(),
                event.getFormat(),
                event.getDates(),
                event.getDescription(),
                event.getWebsite(),
                locations,
                event.getModifiedAt());
    }

    private static @Nullable LocalDate day(@Nullable Date date) {
        return date == null ? null : date.toLocalDate();
    }

    /** Places are restored without the checks: they were checked when stored. */
    private Locations locations(EventId id) {
        return new Locations(jdbc.sql("""
                        SELECT COALESCE(l.country_id, ci.country_id) AS country_id, l.city_id,
                               COALESCE(l.is_primary, FALSE) AS is_primary
                        FROM entity_location l LEFT JOIN city ci ON ci.id = l.city_id
                        WHERE l.entity_type = :owner AND l.entity_id = :id
                        ORDER BY l.is_primary DESC, l.id""")
                .param("owner", OWNER)
                .param("id", id.value())
                .query((rs, row) -> {
                    UUID country = rs.getObject("country_id", UUID.class);
                    UUID city = rs.getObject("city_id", UUID.class);
                    return new Location(
                            Place.restore(
                                    country == null ? null : new CountryId(country),
                                    city == null ? null : new CityId(city)),
                            rs.getBoolean("is_primary"));
                })
                .list());
    }

    @Override
    public void save(Event event) {
        EventFormat format = event.getFormat();
        EventDescription description = event.getDescription();
        EventWebsite website = event.getWebsite();
        LocalDate start = event.getDates().start();
        LocalDate end = event.getDates().end();
        Year year = event.getDates().year();
        jdbc.sql("""
                        INSERT INTO event (id, name, type, format, date_start, date_end, year, description, website,
                                           modified_at)
                        VALUES (:id, :name, :type, :format, :start, :end, :year, :description, :website, :modifiedAt)
                        ON CONFLICT (id) DO UPDATE SET
                            name = EXCLUDED.name, type = EXCLUDED.type, format = EXCLUDED.format,
                            date_start = EXCLUDED.date_start, date_end = EXCLUDED.date_end, year = EXCLUDED.year,
                            description = EXCLUDED.description, website = EXCLUDED.website,
                            modified_at = EXCLUDED.modified_at""")
                .param("id", event.getId().value())
                .param("name", event.getTitle().value())
                .param("type", event.getKind().code())
                .param("format", format == null ? null : format.code(), Types.VARCHAR)
                .param("start", start == null ? null : Date.valueOf(start), Types.DATE)
                .param("end", end == null ? null : Date.valueOf(end), Types.DATE)
                .param("year", year == null ? null : year.getValue(), Types.INTEGER)
                .param("description", description == null ? null : description.value(), Types.VARCHAR)
                .param("website", website == null ? null : website.value(), Types.VARCHAR)
                .param("modifiedAt", Timestamp.from(event.getModifiedAt()))
                .update();
        deleteLocations(event.getId());
        event.getLocations().all().forEach(location -> {
            CountryId country = location.place().country();
            CityId city = location.place().city();
            jdbc.sql("""
                            INSERT INTO entity_location (entity_type, entity_id, country_id, city_id, is_primary)
                            VALUES (:owner, :id, :country, :city, :primary)""")
                    .param("owner", OWNER)
                    .param("id", event.getId().value())
                    .param("country", country == null ? null : country.value(), Types.OTHER)
                    .param("city", city == null ? null : city.value(), Types.OTHER)
                    .param("primary", location.primary())
                    .update();
        });
    }

    /** An event still holding a compo stays: the compo protects it, also from a deletion running at the same time. */
    @Override
    public void delete(Event event) {
        deleteLocations(event.getId());
        try {
            jdbc.sql("DELETE FROM event WHERE id = :id")
                    .param("id", event.getId().value())
                    .update();
        } catch (DataIntegrityViolationException e) {
            throw new EventHasComposException();
        }
    }

    private void deleteLocations(EventId id) {
        jdbc.sql("DELETE FROM entity_location WHERE entity_type = :owner AND entity_id = :id")
                .param("owner", OWNER)
                .param("id", id.value())
                .update();
    }

    @Override
    public boolean anyIn(EventId event) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM compo WHERE event_id = :id)")
                .param("id", event.value())
                .query(Boolean.class)
                .single();
    }

    @Override
    public boolean holds(EventId event) {
        // Shared lock: the event is not deleted while its new compo is being stored.
        return !jdbc.sql("SELECT id FROM event WHERE id = :id FOR SHARE")
                .param("id", event.value())
                .query(UUID.class)
                .list()
                .isEmpty();
    }
}
