package com.archive.backend.category.web;

import static com.archive.backend.journal.JournalReads.assertModifiedSince;
import static com.archive.backend.journal.JournalReads.before;
import static com.archive.backend.journal.JournalReads.journal;
import static com.archive.backend.user.TestActors.ADMIN;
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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Every change of a category is written to the journal and moves the moment it was changed (docs/domain/journal.md). */
@IntegrationTest
@Transactional
@Rollback
class CategoryJournalIT {

    /** The category of games of the tree the migrations bring. */
    private static final UUID GAMES = UUID.fromString("081bf3a1-782b-5a8b-8d12-3b155e0a58cb");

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
        String body = mvc.perform(post("/api/categories")
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titles\":{\"ru\":\"Экшен\",\"en\":\"Action\"},\"parentId\":\"" + GAMES + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void writesWhoAddedACategoryAndWithWhat() throws Exception {
        String id = create();

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestAdmin"))
                .andExpect(jsonPath("$.content[0].action").value("category.create"))
                .andExpect(jsonPath("$.content[0].subject.type").value("category"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].target").isEmpty())
                .andExpect(jsonPath("$.content[0].parameters.titles.en").value("Action"))
                .andExpect(jsonPath("$.content[0].parameters.parent").value(GAMES.toString()))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
    }

    @Test
    void writesAnEditedCategoryAndMovesItsModificationMoment() throws Exception {
        String id = create();
        Instant before = before();

        mvc.perform(put("/api/categories/{id}", id)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titles\":{\"ru\":\"Аркады\",\"en\":\"Arcade\"},\"parentId\":null}"))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("category.update"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].parameters.titles.en").value("Arcade"));
        assertModifiedSince(mvc, before, "/api/public/v1/categories/{id}", id);
    }

    @Test
    void writesADeletedCategory() throws Exception {
        String id = create();

        mvc.perform(delete("/api/categories/{id}", id).with(TestActors.bearer(accessTokens, ADMIN)))
                .andExpect(status().isNoContent());

        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("category.delete"))
                .andExpect(jsonPath("$.content[0].subject.id").value(id))
                .andExpect(jsonPath("$.content[0].subject.title").isEmpty());
    }
}
