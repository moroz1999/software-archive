package com.archive.backend.publicapi.web;

import static com.archive.backend.publicapi.PublicApiRows.group;
import static com.archive.backend.publicapi.PublicApiRows.label;
import static com.archive.backend.publicapi.PublicApiRows.person;
import static com.archive.backend.publicapi.PublicApiRows.release;
import static com.archive.backend.publicapi.PublicApiRows.software;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.publicapi.PublicApiRows;
import com.archive.backend.user.TestActors;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * A reader of the public API learns when each entry was last changed and reads only what changed since a moment, to
 * keep a copy of the archive up to date (docs/domain/public-api.md).
 */
@IntegrationTest
@Transactional
@Rollback
class PublicModificationsIT {

    private static final Instant OLD = Instant.parse("2021-01-01T00:00:00Z");
    private static final Instant NEW = Instant.parse("2025-06-01T12:00:00Z");
    private static final String SINCE = "2024-01-01T00:00:00Z";

    private static final UUID ELITE = id(1);
    private static final UUID TETRIS = id(2);
    private static final UUID ELITE_DISK = id(11);
    private static final UUID TETRIS_DISK = id(12);
    private static final UUID BELL = id(21);
    private static final UUID PAJITNOV = id(22);
    private static final UUID ACORNSOFT = id(23);
    private static final UUID CREW = id(24);
    private static final UUID FIREBIRD = id(25);
    private static final UUID GHOST = id(26);
    private static final UUID ASSEMBLY = id(31);
    private static final UUID CONTEST = id(32);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return PublicApiRows.id("00b9", n);
    }

    /** Of each kind one entry changed long ago and one changed lately. */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        software(jdbc, ELITE, "Elite", "vector");
        software(jdbc, TETRIS, "Tetris", "vector");
        release(jdbc, ELITE_DISK, ELITE, "Elite disk", "original");
        release(jdbc, TETRIS_DISK, TETRIS, "Tetris disk", "original");
        person(jdbc, BELL, "Ian Bell");
        person(jdbc, PAJITNOV, "Alexey Pajitnov");
        group(jdbc, ACORNSOFT, "Acornsoft");
        group(jdbc, CREW, "Crew");
        label(jdbc, FIREBIRD, "Firebird", null, null, false);
        label(jdbc, GHOST, "Ghost", null, null, false);
        jdbc.update("INSERT INTO event (id, name, type, year) VALUES (?, 'Assembly', 'demoparty', 2024)", ASSEMBLY);
        jdbc.update("INSERT INTO event (id, name, type, year) VALUES (?, 'Contest', 'competition', 1999)", CONTEST);
        modified("software", TETRIS, OLD);
        modified("software", ELITE, NEW);
        modified("software_release", TETRIS_DISK, OLD);
        modified("software_release", ELITE_DISK, NEW);
        modified("person", PAJITNOV, OLD);
        modified("person", BELL, NEW);
        modified("\"group\"", CREW, OLD);
        modified("\"group\"", ACORNSOFT, NEW);
        modified("label", GHOST, OLD);
        modified("label", FIREBIRD, NEW);
        modified("event", CONTEST, OLD);
        modified("event", ASSEMBLY, NEW);
    }

    private void modified(String table, UUID id, Instant at) {
        jdbc.update("UPDATE %s SET modified_at = ? WHERE id = ?".formatted(table), Timestamp.from(at), id);
    }

    @Test
    void givesTheMomentEveryEntryWasLastChangedInListsAndOnItsOwn() throws Exception {
        mvc.perform(get("/api/public/v1/software"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()))
                .andExpect(jsonPath("$.releases[0].modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/releases/{id}", ELITE_DISK))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/people/{id}", BELL))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/groups/{id}", ACORNSOFT))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/labels/{id}", FIREBIRD))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
        mvc.perform(get("/api/public/v1/events/{id}", ASSEMBLY))
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
    }

    @Test
    void givesTheMomentACategoryWasLastChanged() throws Exception {
        UUID games = PublicApiRows.GAMES;
        jdbc.update("UPDATE category SET modified_at = ? WHERE id = ?", Timestamp.from(NEW), games);

        mvc.perform(get("/api/public/v1/categories/{id}", games))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modifiedAt").value(NEW.toString()));
    }

    @Test
    void listsOnlySoftwareChangedSinceAMoment() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE.toString())));
    }

    @Test
    void listsOnlyReleasesChangedSinceAMoment() throws Exception {
        mvc.perform(get("/api/public/v1/releases").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE_DISK.toString())));
    }

    @Test
    void listsOnlyPeopleGroupsAndLabelsChangedSinceAMoment() throws Exception {
        mvc.perform(get("/api/public/v1/people").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(BELL.toString())));
        mvc.perform(get("/api/public/v1/groups").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ACORNSOFT.toString())));
        mvc.perform(get("/api/public/v1/labels").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(FIREBIRD.toString())));
    }

    @Test
    void listsOnlyEventsChangedSinceAMoment() throws Exception {
        mvc.perform(get("/api/public/v1/events").param("modifiedSince", SINCE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ASSEMBLY.toString())));
    }

    @Test
    void countsAnEntryChangedAtTheVeryMomentAsChangedSinceIt() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("modifiedSince", NEW.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE.toString())));
    }

    @Test
    void refusesAMomentThatIsNoMoment() throws Exception {
        for (String list : new String[] {"software", "releases", "people", "groups", "labels", "events"}) {
            mvc.perform(get("/api/public/v1/" + list).param("modifiedSince", "yesterday"))
                    .andExpect(status().isBadRequest());
        }
    }
}
