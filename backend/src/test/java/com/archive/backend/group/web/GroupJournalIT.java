package com.archive.backend.group.web;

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

/** Every change of a group is written to the journal and moves the moment it was changed (docs/domain/journal.md). */
@IntegrationTest
@Transactional
@Rollback
class GroupJournalIT {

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
        String body = mvc.perform(post("/api/groups")
                        .with(TestActors.bearer(accessTokens, MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Crew", "notes": null, "types": [],
                                 "labels": [{"id": null, "name": "CRW"}], "locations": [], "members": []}"""))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void writesWhoAddedAGroupAndWithWhat() throws Exception {
        String id = create();

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestMember"))
                .andExpect(jsonPath("$.content[0].action").value("group.create"))
                .andExpect(jsonPath("$.content[0].subject.type").value("group"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].subject.title").value("Crew"))
                .andExpect(jsonPath("$.content[0].parameters.name").value("Crew"))
                .andExpect(jsonPath("$.content[0].parameters.labels[0].name").value("CRW"))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
    }

    @Test
    void writesAnEditedGroupAndMovesItsModificationMoment() throws Exception {
        String id = create();
        Instant before = before();

        mvc.perform(put("/api/groups/{id}", id)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Crew 2", "notes": "Coders", "types": [], "labels": [], "locations": [],
                                 "members": []}"""))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestAdmin"))
                .andExpect(jsonPath("$.content[0].action").value("group.update"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].parameters.name").value("Crew 2"))
                .andExpect(jsonPath("$.content[0].parameters.notes").value("Coders"));
        assertModifiedSince(mvc, before, "/api/public/v1/groups/{id}", id);
    }

    @Test
    void writesADeletedGroup() throws Exception {
        String id = create();

        mvc.perform(delete("/api/groups/{id}", id).with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("group.delete"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id));
    }
}
