package com.archive.backend.event.infra;

import static com.archive.backend.user.TestActors.ADMIN_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.IntegrationTest;
import com.archive.backend.user.TestActors;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

/** The database itself keeps the results of competitions whole, whatever writes to it (docs/domain/events.md). */
@IntegrationTest
@Transactional
@Rollback
class EventSchemaMigrationIT {

    private static final UUID EVENT = id(1);
    private static final UUID COMPO = id(2);
    private static final UUID ELITE = id(3);
    private static final UUID ENTRY = id(4);

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-00e1-%012d".formatted(n));
    }

    /** CC 2024 with its compo Tiny Intro, where Elite took the first place. */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by) VALUES (?, 'Elite', 'vector', ?)",
                ELITE,
                ADMIN_ID.value());
        jdbc.update("""
                INSERT INTO event (id, name, type, format, date_start, date_end, year)
                VALUES (?, 'CC 2024', 'demoparty', 'physical', '2024-08-24', '2024-08-25', NULL)""", EVENT);
        jdbc.update(
                "INSERT INTO compo (id, event_id, name, category, results_url) VALUES (?, ?, 'Tiny Intro', 'intro', NULL)",
                COMPO,
                EVENT);
        jdbc.update(
                "INSERT INTO compo_entry (id, compo_id, software_id, placement) VALUES (?, ?, ?, 1)",
                ENTRY,
                COMPO,
                ELITE);
    }

    @Test
    void aWorkEntersACompoOnlyOnce() {
        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO compo_entry (compo_id, software_id, placement) VALUES (?, ?, 2)", COMPO, ELITE))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aPlaceIsPositive() {
        assertThatThrownBy(() -> jdbc.update("UPDATE compo_entry SET placement = 0 WHERE id = ?", ENTRY))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anEndNeverPrecedesTheStart() {
        assertThatThrownBy(() -> jdbc.update("UPDATE event SET date_end = '2024-08-01' WHERE id = ?", EVENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anEndNeverPrecedesTheDocumentedYear() {
        assertThatThrownBy(() -> jdbc.update("UPDATE event SET date_start = NULL, year = 2025 WHERE id = ?", EVENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aFormatIsPhysicalOnlineOrUnknown() {
        jdbc.update("UPDATE event SET format = 'online' WHERE id = ?", EVENT);
        jdbc.update("UPDATE event SET format = NULL WHERE id = ?", EVENT);
        assertThatThrownBy(() -> jdbc.update("UPDATE event SET format = 'hybrid' WHERE id = ?", EVENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aCompoBelongsToAnEvent() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO compo (name) VALUES ('Lost')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anEntryLinksACompoAndAWork() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO compo_entry (compo_id) VALUES (?)", COMPO))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aWorkWithResultsIsNotDeleted() {
        assertThatThrownBy(() -> jdbc.update("DELETE FROM software WHERE id = ?", ELITE))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aCompoWithEntriesIsNotDeleted() {
        assertThatThrownBy(() -> jdbc.update("DELETE FROM compo WHERE id = ?", COMPO))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anEventWithCompoIsNotDeleted() {
        assertThatThrownBy(() -> jdbc.update("DELETE FROM event WHERE id = ?", EVENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theTypesOfCompoAreTheOnesOfZxArtAndGeneral() {
        List<String> codes = jdbc.queryForList("SELECT code FROM compo_category", String.class);

        assertThat(codes)
                .containsExactlyInAnyOrder(
                        "general",
                        "2d_demo",
                        "basic",
                        "demo",
                        "enhanced",
                        "intro",
                        "intro8",
                        "intro16",
                        "intro32",
                        "intro64",
                        "intro128",
                        "intro256",
                        "intro512",
                        "intro1k",
                        "intro4k",
                        "invitation",
                        "procedural256",
                        "procedural512",
                        "procedural1k",
                        "procedural4k",
                        "realtime_coding",
                        "game",
                        "basic_game",
                        "wild",
                        "related",
                        "graphics",
                        "out",
                        "gravedigger",
                        "musicdisk",
                        "utility",
                        "onescene",
                        "amigademo");
    }
}
