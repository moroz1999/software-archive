package com.archive.backend.event.web;

import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.ADMIN_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.archive.backend.IntegrationTest;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Results entered at the same time by two editors, or while a work is deleted, stay consistent (docs/backend.md). */
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@IntegrationTest
class CompoEntryRaceIT {

    private static final UUID ELITE = UUID.fromString("00000000-0000-0000-00e2-000000000001");
    private static final int ROUNDS = 5;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
    }

    @AfterEach
    void stop() {
        executor.shutdownNow();
        jdbc.update("DELETE FROM compo_entry");
        jdbc.update("DELETE FROM compo");
        jdbc.update("DELETE FROM event");
        jdbc.update("DELETE FROM software WHERE id = ?", ELITE);
    }

    private void software() {
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by) VALUES (?, 'Elite', 'vector', ?)",
                ELITE,
                ADMIN_ID.value());
    }

    private String created(RequestBuilder request) throws Exception {
        return JsonPath.read(mvc.perform(request).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private RequestBuilder json(String path, String body, Object... variables) {
        return post(path, variables)
                .with(TestActors.bearer(accessTokens, ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private String compo() throws Exception {
        String event = created(json("/api/events", """
                {"title": "CC", "kind": "demoparty", "format": null, "startDate": null, "endDate": null,
                 "year": 2024, "description": null, "website": null, "locations": []}"""));
        return event + "/compos/" + created(json("/api/events/{id}/compos", """
                {"title": "Tiny Intro", "type": "intro", "resultsUrl": null}""", event));
    }

    private RequestBuilder entry(String compo) {
        return json("/api/events/" + compo + "/entries", """
                {"software": "%s", "place": 1, "notes": null}""".formatted(ELITE));
    }

    /** Runs both requests at once and answers with their responses in the same order. */
    private List<MockHttpServletResponse> atOnce(RequestBuilder first, RequestBuilder second) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<MockHttpServletResponse>> running = new ArrayList<>();
        for (RequestBuilder request : List.of(first, second)) {
            Callable<MockHttpServletResponse> call = () -> {
                start.await();
                return mvc.perform(request).andReturn().getResponse();
            };
            running.add(executor.submit(call));
        }
        start.countDown();
        List<MockHttpServletResponse> responses = new ArrayList<>();
        for (Future<MockHttpServletResponse> response : running) {
            responses.add(response.get());
        }
        return responses;
    }

    private int entries(String compo) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM compo_entry WHERE compo_id = ?",
                Integer.class,
                UUID.fromString(compo.substring(compo.lastIndexOf('/') + 1)));
        return count == null ? 0 : count;
    }

    @Test
    void twoEditorsEnteringTheSameWorkAtOnceAddItOnce() throws Exception {
        software();
        for (int round = 0; round < ROUNDS; round++) {
            String compo = compo();

            List<MockHttpServletResponse> responses = atOnce(entry(compo), entry(compo));

            assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(201, 409);
            assertThat(responses)
                    .filteredOn(response -> response.getStatus() == 409)
                    .extracting(response -> JsonPath.read(response.getContentAsString(), "$.code"))
                    .containsExactly("compo.entry-duplicate");
            assertThat(entries(compo)).isEqualTo(1);
        }
    }

    @Test
    void aWorkDeletedWhileItIsEnteredEitherStaysWithItsResultOrGoesWithoutOne() throws Exception {
        for (int round = 0; round < ROUNDS; round++) {
            software();
            String compo = compo();

            List<MockHttpServletResponse> responses = atOnce(
                    entry(compo), delete("/api/software/{id}", ELITE).with(TestActors.bearer(accessTokens, ADMIN)));

            int entered = responses.get(0).getStatus();
            int deleted = responses.get(1).getStatus();
            if (entered == 201) {
                assertThat(deleted).isEqualTo(422);
                assertThat(JsonPath.<String>read(responses.get(1).getContentAsString(), "$.code"))
                        .isEqualTo("software.has-compo-entries");
                assertThat(entries(compo)).isEqualTo(1);
                jdbc.update("DELETE FROM compo_entry");
                jdbc.update("DELETE FROM software WHERE id = ?", ELITE);
            } else {
                assertThat(entered).isEqualTo(422);
                assertThat(JsonPath.<String>read(responses.get(0).getContentAsString(), "$.code"))
                        .isEqualTo("compo.software-unknown");
                assertThat(deleted).isEqualTo(204);
                assertThat(entries(compo)).isZero();
            }
        }
    }
}
