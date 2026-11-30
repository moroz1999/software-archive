package com.archive.backend.event.infra;

import com.archive.backend.event.read.CompoDetails;
import com.archive.backend.event.read.CompoLink;
import com.archive.backend.event.read.CompoResult;
import com.archive.backend.event.read.EntryWork;
import com.archive.backend.event.read.EventCatalogItem;
import com.archive.backend.event.read.EventCompo;
import com.archive.backend.event.read.EventCompoEntry;
import com.archive.backend.event.read.EventDetails;
import com.archive.backend.event.read.EventLink;
import com.archive.backend.event.read.EventLocation;
import com.archive.backend.event.read.EventParticipations;
import com.archive.backend.event.read.EventPlace;
import com.archive.backend.event.read.EventReadRepository;
import com.archive.backend.event.read.EventYear;
import com.archive.backend.event.read.Participation;
import com.archive.backend.event.read.ParticipationEvent;
import com.archive.backend.geo.read.GeoNameSql;
import com.archive.backend.geo.read.LocationsSql;
import com.archive.backend.hardware.read.HardwareNameSql;
import com.archive.backend.software.read.CardMadeBySql;
import com.archive.backend.software.read.CardScreenshotsSql;
import com.archive.backend.software.read.ReleaseDateSql;
import com.archive.backend.software.read.SoftwareScreenshot;
import com.archive.backend.software.read.SoftwareSummary;
import com.archive.backend.vote.read.CardRatingSql;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Events, compos and results read with plain SQL. Works are joined as they are now, so a new title or platform shows
 * in every result at once (docs/features/events.md).
 */
@Repository
@RequiredArgsConstructor
public class JdbcEventReadRepository implements EventReadRepository {

    /** The newest first, by the catalog year, then by the date recorded; a stable tie-break by title and id. */
    private static final String NEWEST_FIRST =
            "e.catalog_year DESC NULLS LAST, COALESCE(e.date_start, e.date_end) DESC NULLS LAST, e.name, e.id";

    private final JdbcClient jdbc;

    @Override
    public Page<EventCatalogItem> catalog(
            @Nullable Integer year, @Nullable String kind, boolean byTitle, Pageable pageable, String language) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();
        if (year != null) {
            conditions.add("e.catalog_year = :year");
            params.put("year", year);
        }
        if (kind != null) {
            conditions.add("e.type = :kind");
            params.put("kind", kind);
        }
        String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        long total = jdbc.sql("SELECT count(*) FROM event e" + where)
                .params(params)
                .query(Long.class)
                .single();
        params.put("language", language);
        params.put("limit", pageable.getPageSize());
        params.put("offset", pageable.getOffset());
        List<EventCatalogItem> content = jdbc.sql("""
                        SELECT e.id, e.name, e.type, e.format, e.date_start, e.date_end, e.year,
                               p.country_id, p.country, p.city_id, p.city
                        FROM event e
                        LEFT JOIN LATERAL (
                            SELECT co.id AS country_id, %s AS country, ci.id AS city_id, %s AS city
                            FROM entity_location l
                            LEFT JOIN city ci ON ci.id = l.city_id
                            LEFT JOIN country co ON co.id = COALESCE(l.country_id, ci.country_id)
                            WHERE l.entity_type = 'EVENT' AND l.entity_id = e.id
                            ORDER BY l.is_primary DESC NULLS LAST, l.id
                            LIMIT 1) p ON TRUE
                        %s
                        ORDER BY %s
                        LIMIT :limit OFFSET :offset""".formatted(
                                GeoNameSql.country("co.id"),
                                GeoNameSql.city("ci.id"),
                                where,
                                byTitle ? "e.name, e.id" : NEWEST_FIRST))
                .params(params)
                .query((rs, row) -> new EventCatalogItem(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getString("format"),
                        day(rs.getDate("date_start")),
                        day(rs.getDate("date_end")),
                        number(rs, "year"),
                        place(rs)))
                .list();
        return new PageImpl<>(content, pageable, total);
    }

    private static @Nullable EventPlace place(ResultSet rs) throws SQLException {
        UUID country = rs.getObject("country_id", UUID.class);
        UUID city = rs.getObject("city_id", UUID.class);
        if (country == null && city == null) {
            return null;
        }
        return new EventPlace(country, rs.getString("country"), city, rs.getString("city"));
    }

    @Override
    public List<EventYear> years() {
        return jdbc.sql("""
                        SELECT catalog_year, count(*) AS events FROM event
                        WHERE catalog_year IS NOT NULL
                        GROUP BY catalog_year ORDER BY catalog_year DESC""")
                .query((rs, row) -> new EventYear(rs.getInt("catalog_year"), rs.getInt("events")))
                .list();
    }

    @Override
    public Optional<EventDetails> event(UUID id, boolean canChange, String language) {
        return jdbc.sql("""
                        SELECT id, name, type, format, date_start, date_end, year, description, website
                        FROM event WHERE id = :id""")
                .param("id", id)
                .query((rs, row) -> new EventDetails(
                        id,
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getString("format"),
                        day(rs.getDate("date_start")),
                        day(rs.getDate("date_end")),
                        number(rs, "year"),
                        rs.getString("description"),
                        rs.getString("website"),
                        locations(id, language),
                        canChange))
                .optional();
    }

    private List<EventLocation> locations(UUID id, String language) {
        return jdbc.sql(LocationsSql.of("EVENT"))
                .param("id", id)
                .param("language", language)
                .query((rs, row) -> new EventLocation(
                        rs.getObject("country_id", UUID.class),
                        rs.getString("country"),
                        rs.getObject("city_id", UUID.class),
                        rs.getString("city"),
                        rs.getBoolean("is_primary")))
                .list();
    }

    @Override
    public boolean eventExists(UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM event WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    @Override
    public List<EventCompo> eventCompos(UUID event) {
        Map<UUID, List<EventCompoEntry>> entries = new HashMap<>();
        jdbc.sql("""
                        SELECT ce.compo_id, ce.id AS entry_id, ce.placement, ce.notes,
                               s.id, s.title, %s AS release_date, %s AS screenshots, %s AS made_by, %s
                        FROM compo c
                        JOIN compo_entry ce ON ce.compo_id = c.id
                        JOIN software s ON s.id = ce.software_id
                        WHERE c.event_id = :event
                        ORDER BY ce.placement NULLS LAST, s.title, ce.id""".formatted(
                                ReleaseDateSql.of("s"),
                                CardScreenshotsSql.of("s"),
                                CardMadeBySql.of("s"),
                                CardRatingSql.of("s")))
                .param("event", event)
                .query((rs, row) -> {
                    entries.computeIfAbsent(rs.getObject("compo_id", UUID.class), compo -> new ArrayList<>())
                            .add(new EventCompoEntry(
                                    rs.getObject("entry_id", UUID.class),
                                    number(rs, "placement"),
                                    rs.getString("notes"),
                                    card(rs)));
                    return row;
                })
                .list();
        return jdbc.sql("SELECT c.id, c.name, c.category FROM compo c WHERE c.event_id = :event ORDER BY c.name, c.id")
                .param("event", event)
                .query((rs, row) -> {
                    UUID id = rs.getObject("id", UUID.class);
                    return new EventCompo(
                            id,
                            rs.getString("name"),
                            rs.getString("category"),
                            List.copyOf(entries.getOrDefault(id, List.of())));
                })
                .list();
    }

    /** The work of an entry as the card of a list shows it. */
    private static SoftwareSummary card(ResultSet rs) throws SQLException {
        return new SoftwareSummary(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                rs.getString("release_date"),
                Arrays.stream((UUID[]) rs.getArray("screenshots").getArray())
                        .map(SoftwareScreenshot::new)
                        .toList(),
                Arrays.asList((String[]) rs.getArray("made_by").getArray()),
                rs.getDouble("rating"),
                rs.getInt("votes_amount"));
    }

    @Override
    public Optional<CompoDetails> compo(UUID event, UUID id, boolean canChange) {
        return jdbc.sql("""
                        SELECT c.name, c.category, c.results_url, e.name AS event
                        FROM compo c JOIN event e ON e.id = c.event_id
                        WHERE c.id = :id AND c.event_id = :event""")
                .param("id", id)
                .param("event", event)
                .query((rs, row) -> new CompoDetails(
                        id,
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getString("results_url"),
                        new EventLink(event, rs.getString("event")),
                        canChange))
                .optional();
    }

    @Override
    public Page<CompoResult> results(UUID compo, Pageable pageable, String language) {
        long total = jdbc.sql("SELECT count(*) FROM compo_entry WHERE compo_id = :compo")
                .param("compo", compo)
                .query(Long.class)
                .single();
        List<CompoResult> content = jdbc.sql("""
                        SELECT ce.id, ce.placement, ce.notes, s.id AS software_id, s.title, %s AS platform
                        FROM compo_entry ce JOIN software s ON s.id = ce.software_id
                        WHERE ce.compo_id = :compo
                        ORDER BY ce.placement NULLS LAST, s.title, ce.id
                        LIMIT :limit OFFSET :offset""".formatted(HardwareNameSql.platform("s.platform_code")))
                .param("compo", compo)
                .param("language", language)
                .param("limit", pageable.getPageSize())
                .param("offset", pageable.getOffset())
                .query((rs, row) -> new CompoResult(
                        rs.getObject("id", UUID.class), number(rs, "placement"), work(rs), rs.getString("notes")))
                .list();
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public boolean softwareExists(UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM software WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    @Override
    public List<EventParticipations> participations(UUID software) {
        Map<ParticipationEvent, List<Participation>> events = new LinkedHashMap<>();
        jdbc.sql("""
                        SELECT e.id AS event_id, e.name AS event, e.date_start, e.date_end, e.year,
                               c.id AS compo_id, c.name AS compo, ce.id, ce.placement, ce.notes
                        FROM compo_entry ce
                        JOIN compo c ON c.id = ce.compo_id
                        JOIN event e ON e.id = c.event_id
                        WHERE ce.software_id = :software
                        ORDER BY %s, c.name, c.id""".formatted(NEWEST_FIRST))
                .param("software", software)
                .query((rs, row) -> {
                    events.computeIfAbsent(
                                    new ParticipationEvent(
                                            rs.getObject("event_id", UUID.class),
                                            rs.getString("event"),
                                            day(rs.getDate("date_start")),
                                            day(rs.getDate("date_end")),
                                            number(rs, "year")),
                                    event -> new ArrayList<>())
                            .add(new Participation(
                                    rs.getObject("id", UUID.class),
                                    new CompoLink(rs.getObject("compo_id", UUID.class), rs.getString("compo")),
                                    number(rs, "placement"),
                                    rs.getString("notes")));
                    return row;
                })
                .list();
        return events.entrySet().stream()
                .map(event -> new EventParticipations(event.getKey(), List.copyOf(event.getValue())))
                .toList();
    }

    private static EntryWork work(ResultSet rs) throws SQLException {
        return new EntryWork(rs.getObject("software_id", UUID.class), rs.getString("title"), rs.getString("platform"));
    }

    private static @Nullable LocalDate day(@Nullable Date date) {
        return date == null ? null : date.toLocalDate();
    }

    /** A nullable whole number of the row. */
    private static @Nullable Integer number(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
