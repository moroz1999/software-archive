package com.archive.backend.importer.infra;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.importer.domain.source.MatchingEvents;
import com.archive.backend.software.domain.SoftwareId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcMatchingEvents implements MatchingEvents {

    /** A title by its letters and digits alone, whatever its case: "CAFe'2019" is "cafe2019". */
    private static final String KEY = "lower(regexp_replace(%s, '[^[:alnum:]]', '', 'g'))";

    private final JdbcClient jdbc;

    @Override
    public List<EventId> events(EventTitle title) {
        return jdbc
                .sql("SELECT id FROM event WHERE " + KEY.formatted("name") + " = " + KEY.formatted(":title"))
                .param("title", title.value())
                .query(UUID.class)
                .list()
                .stream()
                .map(EventId::new)
                .toList();
    }

    @Override
    public List<CompoId> compos(EventId event, CompoTitle title) {
        return jdbc
                .sql("SELECT id FROM compo WHERE event_id = :event AND " + KEY.formatted("name") + " = "
                        + KEY.formatted(":title"))
                .param("event", event.value())
                .param("title", title.value())
                .query(UUID.class)
                .list()
                .stream()
                .map(CompoId::new)
                .toList();
    }

    @Override
    public boolean hasResults(SoftwareId software) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM compo_entry WHERE software_id = :software)")
                .param("software", software.value())
                .query(Boolean.class)
                .single();
    }
}
