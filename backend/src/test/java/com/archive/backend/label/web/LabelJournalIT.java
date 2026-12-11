package com.archive.backend.label.web;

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
import com.archive.backend.publicapi.PublicApiRows;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change of a label is written to the journal: what it was done with, and to which person, group or label it
 * went, if any (docs/domain/journal.md).
 */
@IntegrationTest
@Transactional
@Rollback
class LabelJournalIT {

    private static final UUID JANE = PublicApiRows.id("01a1", 1);
    private static final UUID CREW = PublicApiRows.id("01a1", 2);
    private static final UUID SPECTRE = PublicApiRows.id("01a1", 3);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        PublicApiRows.person(jdbc, JANE, "Jane Doe");
        PublicApiRows.group(jdbc, CREW, "Crew");
        PublicApiRows.label(jdbc, SPECTRE, "Spectre", null, null, false);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Actor actor, @Nullable String json)
            throws Exception {
        request.with(TestActors.bearer(accessTokens, actor));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private String create() throws Exception {
        String body = send(post("/api/labels"), MEMBER, "{\"name\": \"Ghost\", \"locations\": []}")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void expectLast(String action, String label, @Nullable String targetType, @Nullable Object target)
            throws Exception {
        ResultActions last = journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value(action))
                .andExpect(jsonPath("$.content[0].subject.type").value("label"))
                .andExpect(jsonPath("$.content[0].subject.id").value(label));
        if (target == null) {
            last.andExpect(jsonPath("$.content[0].target").isEmpty());
        } else {
            last.andExpect(jsonPath("$.content[0].target.type").value(targetType))
                    .andExpect(jsonPath("$.content[0].target.id").value(target.toString()));
        }
    }

    @Test
    void writesWhoAddedALabelAndWithWhat() throws Exception {
        String id = create();

        expectLast("label.create", id, null, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestMember"))
                .andExpect(jsonPath("$.content[0].subject.title").value("Ghost"))
                .andExpect(jsonPath("$.content[0].parameters.name").value("Ghost"))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
    }

    @Test
    void writesAnEditedLabelAndMovesItsModificationMoment() throws Exception {
        String id = create();
        Instant before = before();

        send(put("/api/labels/{id}", id), MEMBER, "{\"name\": \"Ghost 2\", \"owner\": null, \"locations\": []}")
                .andExpect(status().isNoContent());

        expectLast("label.update", id, null, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.name").value("Ghost 2"));
        assertModifiedSince(mvc, before, "/api/public/v1/labels/{id}", id);
    }

    @Test
    void writesADeletedLabel() throws Exception {
        String id = create();

        send(delete("/api/labels/{id}", id), MEMBER, null).andExpect(status().isNoContent());

        expectLast("label.delete", id, null, null);
    }

    @Test
    void writesALabelAttachedToAPersonWithThePersonAsTarget() throws Exception {
        Instant before = before();

        send(post("/api/labels/{id}/owner", SPECTRE), ADMIN, """
                        {"type": "author", "id": "%s", "display": false}""".formatted(JANE))
                .andExpect(status().isNoContent());

        expectLast("label.attach-to-person", SPECTRE.toString(), "person", JANE);
        assertModifiedSince(mvc, before, "/api/public/v1/people/{id}", JANE);
        assertModifiedSince(mvc, before, "/api/public/v1/labels/{id}", SPECTRE);
    }

    @Test
    void writesALabelAttachedToAGroupWithTheGroupAsTarget() throws Exception {
        Instant before = before();

        send(post("/api/labels/{id}/owner", SPECTRE), ADMIN, """
                        {"type": "group", "id": "%s", "display": false}""".formatted(CREW))
                .andExpect(status().isNoContent());

        expectLast("label.attach-to-group", SPECTRE.toString(), "group", CREW);
        assertModifiedSince(mvc, before, "/api/public/v1/groups/{id}", CREW);
    }

    @Test
    void writesALabelGivenToAGroupWithTheGroupAsTarget() throws Exception {
        send(post("/api/labels/{id}/attach-to-group", SPECTRE), ADMIN, "{\"group\": \"%s\"}".formatted(CREW))
                .andExpect(status().isNoContent());

        expectLast("label.give-to-group", SPECTRE.toString(), "group", CREW);
    }

    @Test
    void writesAPersonMadeOfALabelWithTheNewPersonAsTarget() throws Exception {
        String body = send(post("/api/labels/{id}/author", SPECTRE), ADMIN, null)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        expectLast("label.make-person", SPECTRE.toString(), "person", JsonPath.read(body, "$.id"));
    }

    @Test
    void writesAGroupMadeOfALabelWithTheNewGroupAsTarget() throws Exception {
        String body = send(post("/api/labels/{id}/group", SPECTRE), ADMIN, "{\"types\": []}")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        expectLast("label.make-group", SPECTRE.toString(), "group", JsonPath.read(body, "$.id"));
    }

    @Test
    void writesALabelMergedIntoAPersonWithThePersonAsTarget() throws Exception {
        Instant before = before();

        send(post("/api/labels/{id}/merge-into-author", SPECTRE), ADMIN, "{\"author\": \"%s\"}".formatted(JANE))
                .andExpect(status().isNoContent());

        expectLast("label.merge-into-person", SPECTRE.toString(), "person", JANE);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.author").value(JANE.toString()));
        assertModifiedSince(mvc, before, "/api/public/v1/people/{id}", JANE);
    }

    @Test
    void writesALabelMergedIntoAGroupWithTheGroupAsTarget() throws Exception {
        Instant before = before();

        send(post("/api/labels/{id}/merge-into-group", SPECTRE), ADMIN, "{\"group\": \"%s\"}".formatted(CREW))
                .andExpect(status().isNoContent());

        expectLast("label.merge-into-group", SPECTRE.toString(), "group", CREW);
        assertModifiedSince(mvc, before, "/api/public/v1/groups/{id}", CREW);
    }

    @Test
    void writesALabelMergedIntoAnotherLabelWithThatLabelAsTarget() throws Exception {
        String ghost = create();
        Instant before = before();

        send(post("/api/labels/{id}/merge-into-label", SPECTRE), ADMIN, "{\"label\": \"%s\"}".formatted(ghost))
                .andExpect(status().isNoContent());

        expectLast("label.merge-into-label", SPECTRE.toString(), "label", ghost);
        assertModifiedSince(mvc, before, "/api/public/v1/labels/{id}", ghost);
    }
}
