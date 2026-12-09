package com.archive.backend.publicapi.web;

import static com.archive.backend.geo.GeoTestRows.city;
import static com.archive.backend.geo.GeoTestRows.country;
import static com.archive.backend.publicapi.PublicApiRows.location;
import static com.archive.backend.publicapi.PublicApiRows.software;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.publicapi.PublicApiRows;
import com.archive.backend.user.TestActors;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Demoparties and competitions with their compos and results, as the public API gives them. */
@IntegrationTest
@Transactional
@Rollback
class PublicEventsIT {

    private static final UUID FINLAND = id(1);
    private static final UUID HELSINKI = id(2);
    private static final UUID ASSEMBLY = id(11);
    private static final UUID CONTEST = id(12);
    private static final UUID INTRO_COMPO = id(21);
    private static final UUID TINY = id(31);
    private static final UUID HUGE = id(32);
    private static final UUID TINY_ENTRY = id(41);
    private static final UUID HUGE_ENTRY = id(42);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return PublicApiRows.id("00b4", n);
    }

    /** Assembly in Helsinki with an intro compo won by Tiny, Huge unplaced; a competition of 1999 without compos. */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        country(jdbc, FINLAND, "Финляндия", "Finland");
        city(jdbc, HELSINKI, FINLAND, "Хельсинки", "Helsinki");
        jdbc.update("""
                INSERT INTO event (id, name, type, format, date_start, date_end, description, website)
                VALUES (?, 'Assembly 2024', 'demoparty', 'physical', '2024-08-01', '2024-08-04', 'The big one',
                        'https://assembly.example')""", ASSEMBLY);
        jdbc.update("INSERT INTO event (id, name, type, year) VALUES (?, 'Contest', 'competition', 1999)", CONTEST);
        location(jdbc, "EVENT", ASSEMBLY, FINLAND, HELSINKI);
        jdbc.update("""
                INSERT INTO compo (id, event_id, name, category, results_url)
                VALUES (?, ?, 'Tiny Intro', 'intro4k', 'https://assembly.example/results')""", INTRO_COMPO, ASSEMBLY);
        software(jdbc, TINY, "Tiny", "vector");
        software(jdbc, HUGE, "Huge", "vector");
        jdbc.update(
                "INSERT INTO compo_entry (id, compo_id, software_id, placement, notes) VALUES (?, ?, ?, 1, 'Winner')",
                TINY_ENTRY,
                INTRO_COMPO,
                TINY);
        jdbc.update(
                "INSERT INTO compo_entry (id, compo_id, software_id, placement) VALUES (?, ?, ?, NULL)",
                HUGE_ENTRY,
                INTRO_COMPO,
                HUGE);
    }

    @Test
    void listsAllEventsById() throws Exception {
        mvc.perform(get("/api/public/v1/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ASSEMBLY.toString(), CONTEST.toString())))
                .andExpect(jsonPath("$.content[0].title").value("Assembly 2024"))
                .andExpect(jsonPath("$.content[0].kind").value("demoparty"))
                .andExpect(jsonPath("$.content[0].startDate").value("2024-08-01"))
                .andExpect(jsonPath("$.content[0].endDate").value("2024-08-04"))
                .andExpect(jsonPath("$.content[1].year").value(1999))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void refusesAPageOfMoreThanAHundredEntries() throws Exception {
        mvc.perform(get("/api/public/v1/events").param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    void givesAnEventWithItsPlaceItsComposAndTheirResults() throws Exception {
        mvc.perform(get("/api/public/v1/events/{id}", ASSEMBLY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ASSEMBLY.toString()))
                .andExpect(jsonPath("$.title").value("Assembly 2024"))
                .andExpect(jsonPath("$.kind").value("demoparty"))
                .andExpect(jsonPath("$.format").value("physical"))
                .andExpect(jsonPath("$.startDate").value("2024-08-01"))
                .andExpect(jsonPath("$.endDate").value("2024-08-04"))
                .andExpect(jsonPath("$.year").value(nullValue()))
                .andExpect(jsonPath("$.description").value("The big one"))
                .andExpect(jsonPath("$.website").value("https://assembly.example"))
                .andExpect(jsonPath("$.locations[0].country.names.en").value("Finland"))
                .andExpect(jsonPath("$.locations[0].city.names.ru").value("Хельсинки"))
                .andExpect(jsonPath("$.compos[0].id").value(INTRO_COMPO.toString()))
                .andExpect(jsonPath("$.compos[0].title").value("Tiny Intro"))
                .andExpect(jsonPath("$.compos[0].type").value("intro4k"))
                .andExpect(jsonPath("$.compos[0].resultsUrl").value("https://assembly.example/results"))
                .andExpect(jsonPath("$.compos[0].entries[*].id")
                        .value(contains(TINY_ENTRY.toString(), HUGE_ENTRY.toString())))
                .andExpect(jsonPath("$.compos[0].entries[0].place").value(1))
                .andExpect(jsonPath("$.compos[0].entries[0].notes").value("Winner"))
                .andExpect(jsonPath("$.compos[0].entries[0].software.id").value(TINY.toString()))
                .andExpect(jsonPath("$.compos[0].entries[0].software.title").value("Tiny"))
                .andExpect(jsonPath("$.compos[0].entries[1].place").value(nullValue()));
    }

    @Test
    void answersNotFoundForAnEventTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/events/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("event.not-found"));
    }

    @Test
    void refusesAnIdThatIsNoId() throws Exception {
        mvc.perform(get("/api/public/v1/events/{id}", "assembly")).andExpect(status().isBadRequest());
    }
}
