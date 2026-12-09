package com.archive.backend.publicapi.web;

import static com.archive.backend.geo.GeoTestRows.city;
import static com.archive.backend.geo.GeoTestRows.country;
import static com.archive.backend.publicapi.PublicApiRows.ADDED_AT;
import static com.archive.backend.publicapi.PublicApiRows.ADDED_BY_NAME;
import static com.archive.backend.publicapi.PublicApiRows.group;
import static com.archive.backend.publicapi.PublicApiRows.label;
import static com.archive.backend.publicapi.PublicApiRows.location;
import static com.archive.backend.publicapi.PublicApiRows.origin;
import static com.archive.backend.publicapi.PublicApiRows.person;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/** People, groups and labels as the public API gives them (docs/features/public-api.md). */
@IntegrationTest
@Transactional
@Rollback
class PublicAuthorsIT {

    private static final UUID FINLAND = id(1);
    private static final UUID HELSINKI = id(2);
    private static final UUID BELL = id(11);
    private static final UUID BRABEN = id(12);
    private static final UUID ACORNSOFT = id(21);
    private static final UUID CODERS = id(22);
    private static final UUID BELL_NICK = id(31);
    private static final UUID IB = id(32);
    private static final UUID ACORN = id(33);
    private static final UUID GHOST = id(34);
    private static final UUID FIREBIRD = id(35);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return PublicApiRows.id("00b3", n);
    }

    /**
     * Ian Bell, known as Bell and IB, in Helsinki; David Braben by his real name; Acornsoft, a game studio also known as
     * Acorn, in Finland, with Ian Bell and the nobody's Ghost as members and the Coders as a member group; Firebird, a
     * label of nobody.
     */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        country(jdbc, FINLAND, "Финляндия", "Finland");
        jdbc.update("UPDATE country SET code = 'FI' WHERE id = ?", FINLAND);
        city(jdbc, HELSINKI, FINLAND, "Хельсинки", "Helsinki");
        person(jdbc, BELL, "Ian Bell");
        jdbc.update("UPDATE person SET notes = 'Co-author of Elite' WHERE id = ?", BELL);
        person(jdbc, BRABEN, "David Braben");
        group(jdbc, ACORNSOFT, "Acornsoft");
        jdbc.update("UPDATE \"group\" SET notes = 'Publisher of Elite' WHERE id = ?", ACORNSOFT);
        jdbc.update("INSERT INTO group_group_type (group_id, group_type_code) VALUES (?, 'game studio')", ACORNSOFT);
        group(jdbc, CODERS, "Coders");
        label(jdbc, BELL_NICK, "Bell", BELL, null, true);
        label(jdbc, IB, "IB", BELL, null, false);
        label(jdbc, ACORN, "Acorn", null, ACORNSOFT, false);
        label(jdbc, GHOST, "Ghost", null, null, false);
        label(jdbc, FIREBIRD, "Firebird", null, null, false);
        jdbc.update(
                "INSERT INTO group_member (group_id, person_id, role_codes) VALUES (?, ?, '{coder}')", ACORNSOFT, BELL);
        jdbc.update(
                "INSERT INTO group_member (group_id, label_id, role_codes) VALUES (?, ?, '{musician}')",
                ACORNSOFT,
                GHOST);
        jdbc.update("INSERT INTO group_member_group (group_id, member_group_id) VALUES (?, ?)", ACORNSOFT, CODERS);
        location(jdbc, "PERSON", BELL, null, HELSINKI);
        location(jdbc, "GROUP", ACORNSOFT, FINLAND, null);
        location(jdbc, "LABEL", FIREBIRD, FINLAND, HELSINKI);
        origin(jdbc, "AUTHOR", BELL, "7");
        origin(jdbc, "GROUP", ACORNSOFT, "8");
        origin(jdbc, "LABEL", FIREBIRD, "9");
    }

    @Test
    void listsAllPeopleByIdUnderTheirMainNames() throws Exception {
        mvc.perform(get("/api/public/v1/people"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(BELL.toString(), BRABEN.toString())))
                .andExpect(jsonPath("$.content[*].name").value(contains("Bell", "David Braben")))
                .andExpect(jsonPath("$.content[0].addedAt").value(ADDED_AT.toString()))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void givesEverythingTheArchiveKnowsAboutAPerson() throws Exception {
        mvc.perform(get("/api/public/v1/people/{id}", BELL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(BELL.toString()))
                .andExpect(jsonPath("$.name").value("Bell"))
                .andExpect(jsonPath("$.realName").value("Ian Bell"))
                .andExpect(jsonPath("$.notes").value("Co-author of Elite"))
                .andExpect(jsonPath("$.labels[*].id").value(contains(BELL_NICK.toString(), IB.toString())))
                .andExpect(jsonPath("$.labels[*].name").value(contains("Bell", "IB")))
                .andExpect(jsonPath("$.labels[*].displayName").value(contains(true, false)))
                .andExpect(jsonPath("$.groups[0].id").value(ACORNSOFT.toString()))
                .andExpect(jsonPath("$.groups[0].name").value("Acornsoft"))
                .andExpect(jsonPath("$.locations[0].country.id").value(FINLAND.toString()))
                .andExpect(jsonPath("$.locations[0].country.code").value("FI"))
                .andExpect(jsonPath("$.locations[0].country.names.en").value("Finland"))
                .andExpect(jsonPath("$.locations[0].country.names.ru").value("Финляндия"))
                .andExpect(jsonPath("$.locations[0].city.id").value(HELSINKI.toString()))
                .andExpect(jsonPath("$.locations[0].city.names.en").value("Helsinki"))
                .andExpect(jsonPath("$.locations[0].primary").value(true))
                .andExpect(jsonPath("$.origins[0].externalId").value("7"))
                .andExpect(jsonPath("$.addedAt").value(ADDED_AT.toString()))
                .andExpect(content().string(not(containsString(ADDED_BY_NAME))))
                .andExpect(jsonPath("$.addedBy").doesNotExist())
                .andExpect(jsonPath("$.canChange").doesNotExist());
    }

    @Test
    void listsAllGroupsById() throws Exception {
        mvc.perform(get("/api/public/v1/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ACORNSOFT.toString(), CODERS.toString())))
                .andExpect(jsonPath("$.content[*].name").value(contains("Acornsoft", "Coders")));
    }

    @Test
    void givesEverythingTheArchiveKnowsAboutAGroup() throws Exception {
        mvc.perform(get("/api/public/v1/groups/{id}", ACORNSOFT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ACORNSOFT.toString()))
                .andExpect(jsonPath("$.name").value("Acornsoft"))
                .andExpect(jsonPath("$.notes").value("Publisher of Elite"))
                .andExpect(jsonPath("$.types").value(contains("game studio")))
                .andExpect(jsonPath("$.labels[0].id").value(ACORN.toString()))
                .andExpect(jsonPath("$.labels[0].name").value("Acorn"))
                .andExpect(jsonPath("$.members[?(@.person.id == '%s')].label".formatted(BELL))
                        .value(contains(nullValue())))
                .andExpect(jsonPath("$.members[?(@.person.id == '%s')].roles[0]".formatted(BELL))
                        .value(contains("coder")))
                .andExpect(jsonPath("$.members[?(@.label.id == '%s')].label.name".formatted(GHOST))
                        .value(contains("Ghost")))
                .andExpect(jsonPath("$.members[?(@.label.id == '%s')].person".formatted(GHOST))
                        .value(contains(nullValue())))
                .andExpect(jsonPath("$.memberGroups[0].id").value(CODERS.toString()))
                .andExpect(jsonPath("$.locations[0].country.id").value(FINLAND.toString()))
                .andExpect(jsonPath("$.locations[0].city").value(nullValue()))
                .andExpect(jsonPath("$.origins[0].externalId").value("8"))
                .andExpect(jsonPath("$.addedAt").value(ADDED_AT.toString()))
                .andExpect(content().string(not(containsString(ADDED_BY_NAME))));

        mvc.perform(get("/api/public/v1/groups/{id}", CODERS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups[0].id").value(ACORNSOFT.toString()));
    }

    @Test
    void listsAllLabelsById() throws Exception {
        mvc.perform(get("/api/public/v1/labels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id")
                        .value(contains(
                                BELL_NICK.toString(),
                                IB.toString(),
                                ACORN.toString(),
                                GHOST.toString(),
                                FIREBIRD.toString())))
                .andExpect(jsonPath("$.content[0].name").value("Bell"));
    }

    @Test
    void givesALabelWithItsOwnerOnceItIsFoundOut() throws Exception {
        mvc.perform(get("/api/public/v1/labels/{id}", BELL_NICK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bell"))
                .andExpect(jsonPath("$.owner.type").value("person"))
                .andExpect(jsonPath("$.owner.id").value(BELL.toString()))
                .andExpect(jsonPath("$.displayName").value(true));

        mvc.perform(get("/api/public/v1/labels/{id}", ACORN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.type").value("group"))
                .andExpect(jsonPath("$.owner.id").value(ACORNSOFT.toString()))
                .andExpect(jsonPath("$.owner.name").value("Acornsoft"));

        mvc.perform(get("/api/public/v1/labels/{id}", GHOST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value(nullValue()))
                .andExpect(jsonPath("$.groups[0].id").value(ACORNSOFT.toString()));

        mvc.perform(get("/api/public/v1/labels/{id}", FIREBIRD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locations[0].city.id").value(HELSINKI.toString()))
                .andExpect(jsonPath("$.origins[0].externalId").value("9"))
                .andExpect(jsonPath("$.addedAt").value(ADDED_AT.toString()))
                .andExpect(content().string(not(containsString(ADDED_BY_NAME))));
    }

    @Test
    void refusesAPageOfMoreThanAHundredEntries() throws Exception {
        mvc.perform(get("/api/public/v1/people").param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/public/v1/groups").param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/public/v1/labels").param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    void answersNotFoundForAuthorsTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/people/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("author.not-found"));
        mvc.perform(get("/api/public/v1/groups/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("group.not-found"));
        mvc.perform(get("/api/public/v1/labels/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("label.not-found"));
    }

    @Test
    void refusesAnIdThatIsNoId() throws Exception {
        mvc.perform(get("/api/public/v1/people/{id}", "bell")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/public/v1/groups/{id}", "acorn")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/public/v1/labels/{id}", "ghost")).andExpect(status().isBadRequest());
    }
}
