package com.archive.backend.author.web;

import static com.archive.backend.journal.JournalReads.assertModifiedSince;
import static com.archive.backend.journal.JournalReads.before;
import static com.archive.backend.journal.JournalReads.journal;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Every change of a person is written to the journal and moves the moment they were changed (docs/domain/journal.md). */
@IntegrationTest
@Transactional
@Rollback
class AuthorJournalIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
    }

    private String create() throws Exception {
        String body = mvc.perform(post("/api/authors")
                        .with(TestActors.bearer(accessTokens, MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"realName": "Jane Doe", "notes": null,
                                 "labels": [{"id": null, "name": "JD", "display": true}], "locations": []}"""))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void writesWhoAddedAPersonAndWithWhat() throws Exception {
        String id = create();

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestMember"))
                .andExpect(jsonPath("$.content[0].action").value("person.create"))
                .andExpect(jsonPath("$.content[0].subject.type").value("person"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].subject.title").value("JD"))
                .andExpect(jsonPath("$.content[0].parameters.realName").value("Jane Doe"))
                .andExpect(jsonPath("$.content[0].parameters.labels[0].name").value("JD"))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
    }

    @Test
    void writesAnEditedPersonAndMovesTheirModificationMoment() throws Exception {
        String id = create();
        Instant before = before();

        mvc.perform(put("/api/authors/{id}", id)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"realName": "Jane Roe", "notes": "Coder", "labels": [], "locations": []}"""))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestAdmin"))
                .andExpect(jsonPath("$.content[0].action").value("person.update"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].parameters.realName").value("Jane Roe"))
                .andExpect(jsonPath("$.content[0].parameters.notes").value("Coder"));
        assertModifiedSince(mvc, before, "/api/public/v1/people/{id}", id);
    }

    @Test
    void writesADeletedPerson() throws Exception {
        String id = create();

        mvc.perform(delete("/api/authors/{id}", id).with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("person.delete"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id));
    }
}
