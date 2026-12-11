package com.archive.backend.journal.web;

import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.publicapi.PublicApiRows;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * The journal of actions: administrators read all of it with what each action was done with; anybody reads who
 * touched an entry, when and how, on its page (docs/domain/journal.md).
 */
@IntegrationTest
@Transactional
@Rollback
class JournalIT {

    private static final UUID SPECTRE = PublicApiRows.id("01b1", 1);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        PublicApiRows.label(jdbc, SPECTRE, "Spectre", null, null, false);
    }

    private String addPerson(Actor actor) throws Exception {
        String body = mvc.perform(post("/api/authors")
                        .with(TestActors.bearer(accessTokens, actor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"realName": "Jane Doe", "notes": null, "labels": [], "locations": []}"""))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void editPerson(String id, Actor actor) throws Exception {
        mvc.perform(put("/api/authors/{id}", id)
                        .with(TestActors.bearer(accessTokens, actor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"realName": "Jane Roe", "notes": null, "labels": [], "locations": []}"""))
                .andExpect(status().isNoContent());
    }

    private void addLabel() throws Exception {
        mvc.perform(post("/api/labels")
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Ghost\", \"locations\": []}"))
                .andExpect(status().isCreated());
    }

    private ResultActions journal(String... params) throws Exception {
        var request = get("/api/journal").with(TestActors.bearer(accessTokens, ADMIN));
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mvc.perform(request);
    }

    private ResultActions history(String type, Object id) throws Exception {
        return mvc.perform(get("/api/journal/{type}/{id}", type, id));
    }

    @Test
    void showsAdministratorsTheLatestActionsFirstWithWhoDidThemWhenAndWithWhat() throws Exception {
        String jane = addPerson(MEMBER);
        editPerson(jane, ADMIN);

        String body = journal()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].user").value("TestAdmin"))
                .andExpect(jsonPath("$.content[0].action").value("person.update"))
                .andExpect(jsonPath("$.content[0].subject.type").value("person"))
                .andExpect(jsonPath("$.content[0].subject.id").value(jane))
                .andExpect(jsonPath("$.content[0].subject.title").value("Jane Roe"))
                .andExpect(jsonPath("$.content[0].target").isEmpty())
                .andExpect(jsonPath("$.content[0].parameters.realName").value("Jane Roe"))
                .andExpect(jsonPath("$.content[1].user").value("TestMember"))
                .andExpect(jsonPath("$.content[1].action").value("person.create"))
                .andExpect(jsonPath("$.content[1].parameters.realName").value("Jane Doe"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Instant edited = Instant.parse(JsonPath.read(body, "$.content[0].at"));
        Instant added = Instant.parse(JsonPath.read(body, "$.content[1].at"));
        assertThat(edited).isAfterOrEqualTo(added);
    }

    @Test
    void findsTheActionsOfAUserByAPartOfTheirNameWhateverTheCase() throws Exception {
        String jane = addPerson(MEMBER);
        editPerson(jane, ADMIN);

        journal("user", "tMEM")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].user").value(everyItem(is("TestMember"))))
                .andExpect(jsonPath("$.content[*].action").value(contains("person.create")));
    }

    @Test
    void findsTheActionsOnEntriesOfAType() throws Exception {
        addPerson(MEMBER);
        addLabel();

        journal("type", "label")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].subject.type").value(everyItem(is("label"))))
                .andExpect(jsonPath("$.content[*].action").value(hasItem("label.create")))
                .andExpect(jsonPath("$.content[*].action").value(not(hasItem("person.create"))));
    }

    @Test
    void givesTheJournalPageByPage() throws Exception {
        String jane = addPerson(MEMBER);
        editPerson(jane, ADMIN);

        journal("user", "Test", "size", "1", "page", "1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action").value(contains("person.create")))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void refusesAnUnknownTypeOfEntry() throws Exception {
        journal("type", "user").andExpect(status().isBadRequest());
    }

    @Test
    void asksAVisitorToSignInAndRefusesAMember() throws Exception {
        mvc.perform(get("/api/journal"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.required"));
        mvc.perform(get("/api/journal").with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.denied"));
    }

    @Test
    void showsAnybodyWhoTouchedAnEntryWhenAndHowWithoutWhatWith() throws Exception {
        String jane = addPerson(MEMBER);
        editPerson(jane, ADMIN);

        history("person", jane)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].user").value(contains("TestAdmin", "TestMember")))
                .andExpect(jsonPath("$[*].action").value(contains("person.update", "person.create")))
                .andExpect(jsonPath("$[0].at").isNotEmpty())
                .andExpect(jsonPath("$[0]").value(not(hasKey("parameters"))));
    }

    @Test
    void showsInTheHistoryOfAnEntryTheActionsItWasTheTargetOf() throws Exception {
        String jane = addPerson(MEMBER);

        mvc.perform(post("/api/labels/{id}/merge-into-author", SPECTRE)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\": \"%s\"}".formatted(jane)))
                .andExpect(status().isNoContent());

        history("person", jane)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action").value(contains("label.merge-into-person", "person.create")));
        history("label", SPECTRE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action").value(contains("label.merge-into-person")));
    }

    @Test
    void showsOnlyTheMomentOfAnActionOfADeletedAccount() throws Exception {
        String jane = addPerson(MEMBER);
        jdbc.update("DELETE FROM app_user WHERE id = ?", TestActors.MEMBER_ID.value());

        history("person", jane)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("person.create"))
                .andExpect(jsonPath("$[0].user").isEmpty())
                .andExpect(jsonPath("$[0].at").isNotEmpty());
        journal().andExpect(jsonPath("$.content[0].user").isEmpty());
    }

    @Test
    void givesAnEmptyHistoryOfAnEntryNobodyTouched() throws Exception {
        history("label", SPECTRE).andExpect(status().isOk()).andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void refusesTheHistoryOfAnUnknownTypeOrOfAMalformedId() throws Exception {
        history("user", UUID.randomUUID()).andExpect(status().isBadRequest());
        history("person", "jane").andExpect(status().isBadRequest());
    }
}
