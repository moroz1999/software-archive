package com.archive.backend.publicapi.infra;

import com.archive.backend.publicapi.read.EventEntry;
import com.archive.backend.publicapi.read.EventItem;
import com.archive.backend.publicapi.read.PublicEventReadRepository;
import com.archive.backend.publicapi.read.SoftwareReference;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcPublicEventReadRepository implements PublicEventReadRepository {

    private final JdbcClient jdbc;

    @Override
    public Page<EventItem> findEvents(@Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        return PublicSql.page(
                jdbc,
                "e.id, e.name, e.type, e.date_start, e.date_end, e.year, e.modified_at",
                PublicSql.changedSince("event e", "e.modified_at", since, params),
                "e.id",
                params,
                page,
                size,
                (rs, row) -> new EventItem(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        date(rs, "date_start"),
                        date(rs, "date_end"),
                        rs.getObject("year", Integer.class),
                        PublicSql.instant(rs, "modified_at")));
    }

    @Override
    public Optional<EventEntry> findEvent(UUID id) {
        return jdbc.sql("""
                        SELECT e.name, e.type, e.format, e.date_start, e.date_end, e.year, e.description, e.website,
                               e.modified_at
                        FROM event e WHERE e.id = :id
                        """)
                .param("id", id)
                .query((rs, row) -> new EventEntry(
                        id,
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getString("format"),
                        date(rs, "date_start"),
                        date(rs, "date_end"),
                        rs.getObject("year", Integer.class),
                        rs.getString("description"),
                        rs.getString("website"),
                        PublicSql.locations(jdbc, "EVENT", id),
                        compos(id),
                        PublicSql.instant(rs, "modified_at")))
                .optional();
    }

    private List<EventEntry.Compo> compos(UUID event) {
        return jdbc.sql("""
                        SELECT id, name, category, results_url FROM compo
                        WHERE event_id = :event ORDER BY name, id
                        """)
                .param("event", event)
                .query((rs, row) -> {
                    UUID compo = rs.getObject("id", UUID.class);
                    return new EventEntry.Compo(
                            compo,
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getString("results_url"),
                            entries(compo));
                })
                .list();
    }

    /** The works of a compo by their places, the unplaced last. */
    private List<EventEntry.CompoEntry> entries(UUID compo) {
        return jdbc.sql("""
                        SELECT ce.id, ce.placement, ce.notes, s.id AS software_id, s.title
                        FROM compo_entry ce JOIN software s ON s.id = ce.software_id
                        WHERE ce.compo_id = :compo
                        ORDER BY ce.placement NULLS LAST, s.title, ce.id
                        """)
                .param("compo", compo)
                .query((rs, row) -> new EventEntry.CompoEntry(
                        rs.getObject("id", UUID.class),
                        rs.getObject("placement", Integer.class),
                        rs.getString("notes"),
                        new SoftwareReference(rs.getObject("software_id", UUID.class), rs.getString("title"))))
                .list();
    }

    private static @Nullable LocalDate date(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDate.class);
    }
}
