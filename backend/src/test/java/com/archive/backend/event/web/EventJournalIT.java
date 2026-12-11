package com.archive.backend.event.web;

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
import com.archive.backend.publicapi.PublicApiRows;
import com.archive.backend.user.TestActors;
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
 * Every change of an event, of its compos and of the works entered in them is written to the journal as a change of the
 * event; an entered work is its target (docs/domain/journal.md).
 */
@IntegrationTest
@Transactional
@Rollback
class EventJournalIT {

    private static final UUID ELITE = PublicApiRows.id("01e1", 1);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        PublicApiRows.software(jdbc, ELITE, "Elite", "vector");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, @Nullable String json) throws Exception {
        request.with(TestActors.bearer(accessTokens, ADMIN));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String event(String title) {
        return """
                {"title": "%s", "kind": "demoparty", "format": "physical", "startDate": "2024-08-02",
                 "endDate": "2024-08-04", "year": null, "description": null, "website": null, "locations": []}""".formatted(title);
    }

    private String addEvent() throws Exception {
        return idOf(send(post("/api/events"), event("Chaos Constructions")).andExpect(status().isCreated()));
    }

    private String addCompo(String event) throws Exception {
        return idOf(send(post("/api/events/{id}/compos", event), """
                        {"title": "Intro", "type": null, "resultsUrl": null}""").andExpect(status().isCreated()));
    }

    private String addEntry(String event, String compo) throws Exception {
        return idOf(send(post("/api/events/{id}/compos/{compo}/entries", event, compo), """
                        {"software": "%s", "place": 1, "notes": null}""".formatted(ELITE))
                .andExpect(status().isCreated()));
    }

    private void expectLast(String action, String event, @Nullable UUID software) throws Exception {
        ResultActions last = journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestAdmin"))
                .andExpect(jsonPath("$.content[0].action").value(action))
                .andExpect(jsonPath("$.content[0].subject.type").value("event"))
                .andExpect(jsonPath("$.content[0].subject.id").value(event));
        if (software == null) {
            last.andExpect(jsonPath("$.content[0].target").isEmpty());
        } else {
            last.andExpect(jsonPath("$.content[0].target.type").value("software"))
                    .andExpect(jsonPath("$.content[0].target.id").value(software.toString()))
                    .andExpect(jsonPath("$.content[0].target.title").value("Elite"));
        }
    }

    @Test
    void writesWhoAddedAnEventAndWithWhat() throws Exception {
        String event = addEvent();

        expectLast("event.create", event, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].subject.title").value("Chaos Constructions"))
                .andExpect(jsonPath("$.content[0].parameters.title").value("Chaos Constructions"))
                .andExpect(jsonPath("$.content[0].parameters.kind").value("demoparty"))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
    }

    @Test
    void writesAnEditedEventAndMovesItsModificationMoment() throws Exception {
        String event = addEvent();
        Instant before = before();

        send(put("/api/events/{id}", event), event("CC 2024")).andExpect(status().isNoContent());

        expectLast("event.update", event, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.title").value("CC 2024"));
        assertModifiedSince(mvc, before, "/api/public/v1/events/{id}", event);
    }

    @Test
    void writesADeletedEvent() throws Exception {
        String event = addEvent();

        send(delete("/api/events/{id}", event), null).andExpect(status().isNoContent());

        expectLast("event.delete", event, null);
    }

    @Test
    void writesEveryChangeOfACompoAsAChangeOfItsEvent() throws Exception {
        String event = addEvent();

        String compo = addCompo(event);
        expectLast("compo.create", event, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.title").value("Intro"));

        send(put("/api/events/{id}/compos/{compo}", event, compo), """
                        {"title": "4k intro", "type": null, "resultsUrl": null}""").andExpect(status().isNoContent());
        expectLast("compo.update", event, null);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.compo").value(compo))
                .andExpect(jsonPath("$.content[0].parameters.title").value("4k intro"));

        send(delete("/api/events/{id}/compos/{compo}", event, compo), null).andExpect(status().isNoContent());
        expectLast("compo.delete", event, null);
    }

    @Test
    void writesEveryChangeOfAnEntryWithTheWorkAsTarget() throws Exception {
        String event = addEvent();
        String compo = addCompo(event);

        String entry = addEntry(event, compo);
        expectLast("compo-entry.enter", event, ELITE);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.place").value(1));

        send(put("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), """
                        {"software": null, "place": 2, "notes": "Shared"}""")
                .andExpect(status().isNoContent());
        expectLast("compo-entry.correct", event, ELITE);
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].parameters.place").value(2));

        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), null)
                .andExpect(status().isNoContent());
        expectLast("compo-entry.remove", event, ELITE);
    }
}
