package com.archive.backend.event.infra;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.ArchivedWorks;
import com.archive.backend.event.domain.compo.Compo;
import com.archive.backend.event.domain.compo.CompoEntry;
import com.archive.backend.event.domain.compo.CompoEntryDuplicateException;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoHasEntriesException;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoRepository;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.event.domain.compo.CompoType;
import com.archive.backend.event.domain.compo.EnteredWork;
import com.archive.backend.event.domain.compo.EntryNotes;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.event.domain.compo.ResultsUrl;
import com.archive.backend.software.domain.SoftwareId;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The compos with their entries. Loading a compo locks its row until the transaction ends, so changes of its results
 * follow one another (docs/backend.md#repositories); an entry holds the work it names with a shared lock while stored.
 */
@Repository
@RequiredArgsConstructor
public class JdbcCompoRepository implements CompoRepository, ArchivedWorks {

    private final JdbcClient jdbc;

    @Override
    public Optional<Compo> lock(EventId event, CompoId id) {
        return jdbc.sql("""
                        SELECT id, event_id, name, category, results_url FROM compo
                        WHERE id = :id AND event_id = :event FOR UPDATE""")
                .param("id", id.value())
                .param("event", event.value())
                .query((rs, row) -> {
                    String type = rs.getString("category");
                    String resultsUrl = rs.getString("results_url");
                    return new Compo(
                            id,
                            event,
                            new CompoTitle(rs.getString("name")),
                            type == null ? null : CompoType.of(type),
                            resultsUrl == null ? null : new ResultsUrl(resultsUrl),
                            entries(id));
                })
                .optional();
    }

    private List<CompoEntry> entries(CompoId compo) {
        return jdbc.sql("SELECT id, software_id, placement, notes FROM compo_entry WHERE compo_id = :id ORDER BY id")
                .param("id", compo.value())
                .query((rs, row) -> {
                    int place = rs.getInt("placement");
                    boolean placed = !rs.wasNull();
                    String notes = rs.getString("notes");
                    return new CompoEntry(
                            new CompoEntryId(rs.getObject("id", UUID.class)),
                            EnteredWork.restore(new SoftwareId(rs.getObject("software_id", UUID.class))),
                            placed ? new Placement(place) : null,
                            notes == null ? null : new EntryNotes(notes));
                })
                .list();
    }

    @Override
    public void save(Compo compo) {
        CompoType type = compo.getType();
        ResultsUrl resultsUrl = compo.getResultsUrl();
        jdbc.sql("""
                        INSERT INTO compo (id, event_id, name, category, results_url)
                        VALUES (:id, :event, :name, :type, :resultsUrl)
                        ON CONFLICT (id) DO UPDATE SET
                            name = EXCLUDED.name, category = EXCLUDED.category, results_url = EXCLUDED.results_url""")
                .param("id", compo.getId().value())
                .param("event", compo.getEvent().value())
                .param("name", compo.getTitle().value())
                .param("type", type == null ? null : type.code(), Types.VARCHAR)
                .param("resultsUrl", resultsUrl == null ? null : resultsUrl.value(), Types.VARCHAR)
                .update();
        Set<UUID> kept =
                compo.entries().stream().map(entry -> entry.getId().value()).collect(Collectors.toSet());
        jdbc
                .sql("SELECT id FROM compo_entry WHERE compo_id = :id")
                .param("id", compo.getId().value())
                .query(UUID.class)
                .list()
                .stream()
                .filter(stored -> !kept.contains(stored))
                .forEach(gone -> jdbc.sql("DELETE FROM compo_entry WHERE id = :id")
                        .param("id", gone)
                        .update());
        compo.entries().forEach(entry -> save(compo.getId(), entry));
    }

    /** The database keeps a work in a compo once, whatever wrote to it before. */
    private void save(CompoId compo, CompoEntry entry) {
        Placement place = entry.getPlace();
        EntryNotes notes = entry.getNotes();
        try {
            jdbc.sql("""
                            INSERT INTO compo_entry (id, compo_id, software_id, placement, notes)
                            VALUES (:id, :compo, :software, :place, :notes)
                            ON CONFLICT (id) DO UPDATE SET placement = EXCLUDED.placement, notes = EXCLUDED.notes""")
                    .param("id", entry.getId().value())
                    .param("compo", compo.value())
                    .param("software", entry.getWork().software().value())
                    .param("place", place == null ? null : place.value(), Types.INTEGER)
                    .param("notes", notes == null ? null : notes.value(), Types.VARCHAR)
                    .update();
        } catch (DuplicateKeyException e) {
            throw new CompoEntryDuplicateException();
        }
    }

    @Override
    public void delete(Compo compo) {
        try {
            jdbc.sql("DELETE FROM compo WHERE id = :id")
                    .param("id", compo.getId().value())
                    .update();
        } catch (DataIntegrityViolationException e) {
            throw new CompoHasEntriesException();
        }
    }

    @Override
    public boolean holds(SoftwareId software) {
        // Shared lock: the work is not deleted while its new entry is being stored.
        return !jdbc.sql("SELECT id FROM software WHERE id = :id FOR SHARE")
                .param("id", software.value())
                .query(UUID.class)
                .list()
                .isEmpty();
    }
}
