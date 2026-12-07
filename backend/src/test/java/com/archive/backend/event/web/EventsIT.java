package com.archive.backend.event.web;

import static com.archive.backend.geo.GeoTestRows.city;
import static com.archive.backend.geo.GeoTestRows.country;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.ADMIN_ID;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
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

/** Demoparties, competitions, their compos and the results of works, through the REST API (docs/domain/events.md). */
@IntegrationTest
@Transactional
@Rollback
class EventsIT {

    private static final UUID FINLAND = id(1);
    private static final UUID SWEDEN = id(2);
    private static final UUID HELSINKI = id(11);
    private static final UUID ESPOO = id(12);
    private static final UUID ELITE = id(21);
    private static final UUID TETRIS = id(22);
    private static final UUID ZERO = id(23);
    private static final UUID ALPHA = id(24);
    private static final UUID ELITE_DISK = id(31);
    private static final UUID UNKNOWN = id(99);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-00e0-%012d".formatted(n));
    }

    /** Finland with Helsinki and Espoo, Sweden; Elite and Tetris on the Vector, Zero on the BK; a release of Elite. */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        country(jdbc, FINLAND, "Финляндия", "Finland");
        country(jdbc, SWEDEN, "Швеция", "Sweden");
        city(jdbc, HELSINKI, FINLAND, "Хельсинки", "Helsinki");
        city(jdbc, ESPOO, FINLAND, "Эспоо", "Espoo");
        software(ELITE, "Elite", "vector");
        software(TETRIS, "Tetris", "vector");
        software(ZERO, "Zero", "bk");
        jdbc.update("""
                        INSERT INTO software_release (id, software_id, title, type, added_by,
                                                      archive_id, archive_file_name, archive_size)
                        VALUES (?, ?, 'Elite disk', 'original', ?, ?, 'elite.zip', 10)""", ELITE_DISK, ELITE, ADMIN_ID.value(), UUID.randomUUID());
    }

    private void software(UUID id, String title, String platform) {
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by) VALUES (?, ?, ?, ?)",
                id,
                title,
                platform,
                ADMIN_ID.value());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, @Nullable Actor actor, @Nullable String json)
            throws Exception {
        if (actor != null) {
            request.with(TestActors.bearer(accessTokens, actor));
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request.header("Accept-Language", "en"));
    }

    private ResultActions read(String path, Object... variables) throws Exception {
        return send(get(path, variables), null, null);
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String event(String title) {
        return event(title, "demoparty", "physical", "\"2024-08-02\"", "\"2024-08-04\"", null, "[]");
    }

    private static String event(
            String title,
            String kind,
            @Nullable String format,
            @Nullable String startDate,
            @Nullable String endDate,
            @Nullable Integer year,
            String locations) {
        return """
                {"title": "%s", "kind": "%s", "format": %s, "startDate": %s, "endDate": %s, "year": %s,
                 "description": null, "website": null, "locations": %s}""".formatted(
                title, kind, format == null ? "null" : "\"" + format + "\"", startDate, endDate, year, locations);
    }

    private String addEvent(String json) throws Exception {
        return idOf(send(post("/api/events"), ADMIN, json).andExpect(status().isCreated()));
    }

    private static String compo(String title, @Nullable String type) {
        return """
                {"title": "%s", "type": %s, "resultsUrl": null}""".formatted(title, type == null ? "null" : "\"" + type + "\"");
    }

    private String addCompo(String event, String title, @Nullable String type) throws Exception {
        return idOf(send(post("/api/events/{id}/compos", event), ADMIN, compo(title, type))
                .andExpect(status().isCreated()));
    }

    private static String entry(UUID software, @Nullable Integer place, @Nullable String notes) {
        return """
                {"software": "%s", "place": %s, "notes": %s}""".formatted(software, place, notes == null ? "null" : "\"" + notes + "\"");
    }

    private ResultActions enter(String event, String compo, UUID software, @Nullable Integer place) throws Exception {
        return send(post("/api/events/{id}/compos/{compo}/entries", event, compo), ADMIN, entry(software, place, null));
    }

    private String addEntry(String event, String compo, UUID software, @Nullable Integer place) throws Exception {
        return idOf(enter(event, compo, software, place).andExpect(status().isCreated()));
    }

    private int count(String sql, Object... args) {
        Integer count = jdbc.queryForObject(sql, Integer.class, args);
        return count == null ? 0 : count;
    }

    @Test
    void anAdministratorAddsAnEventThatEveryoneReads() throws Exception {
        String json = """
                {"title": "Chaos Constructions 2024", "kind": "demoparty", "format": "physical",
                 "startDate": "2024-08-24", "endDate": "2024-08-25", "year": null,
                 "description": "The oldest party", "website": "https://chaosconstructions.ru",
                 "locations": [{"country": "%s", "city": "%s", "primary": true}, {"country": "%s", "city": null, "primary": false}]}""".formatted(FINLAND, HELSINKI, SWEDEN);
        ResultActions created = send(post("/api/events"), ADMIN, json).andExpect(status().isCreated());
        String event = idOf(created);
        created.andExpect(header().string("Location", "/api/events/" + event));

        read("/api/events/{id}", event)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(event))
                .andExpect(jsonPath("$.title").value("Chaos Constructions 2024"))
                .andExpect(jsonPath("$.kind").value("demoparty"))
                .andExpect(jsonPath("$.format").value("physical"))
                .andExpect(jsonPath("$.startDate").value("2024-08-24"))
                .andExpect(jsonPath("$.endDate").value("2024-08-25"))
                .andExpect(jsonPath("$.year").value(nullValue()))
                .andExpect(jsonPath("$.description").value("The oldest party"))
                .andExpect(jsonPath("$.website").value("https://chaosconstructions.ru"))
                .andExpect(jsonPath("$.locations[*].country").value(contains("Finland", "Sweden")))
                .andExpect(jsonPath("$.locations[0].city").value("Helsinki"))
                .andExpect(jsonPath("$.locations[0].primary").value(true))
                .andExpect(jsonPath("$.canChange").value(false));
        send(get("/api/events/{id}", event), ADMIN, null)
                .andExpect(jsonPath("$.canChange").value(true));
    }

    @Test
    void anEditorChangesEveryDetailOfAnEvent() throws Exception {
        String event = addEvent(event("CC"));

        send(put("/api/events/{id}", event), ADMIN, """
                        {"title": "Chaos Constructions", "kind": "competition", "format": null,
                         "startDate": null, "endDate": null, "year": 1999,
                         "description": "Renamed", "website": "http://cc.org/",
                         "locations": [{"country": "%s", "city": "%s", "primary": true}]}""".formatted(FINLAND, ESPOO))
                .andExpect(status().isNoContent());

        read("/api/events/{id}", event)
                .andExpect(jsonPath("$.title").value("Chaos Constructions"))
                .andExpect(jsonPath("$.kind").value("competition"))
                .andExpect(jsonPath("$.format").value(nullValue()))
                .andExpect(jsonPath("$.startDate").value(nullValue()))
                .andExpect(jsonPath("$.year").value(1999))
                .andExpect(jsonPath("$.website").value("http://cc.org/"))
                .andExpect(jsonPath("$.locations[0].city").value("Espoo"));
    }

    @Test
    void onlyAdministratorsChangeEventsCompoAndResults() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro256");
        String entry = addEntry(event, compo, ELITE, 1);

        refused(null, 401, event, compo, entry);
        refused(MEMBER, 403, event, compo, entry);

        read("/api/events/{id}", event).andExpect(jsonPath("$.title").value("CC"));
        assertThat(count("SELECT count(*) FROM compo_entry")).isEqualTo(1);
    }

    private void refused(@Nullable Actor actor, int expected, String event, String compo, String entry)
            throws Exception {
        send(post("/api/events"), actor, event("Other")).andExpect(status().is(expected));
        send(put("/api/events/{id}", event), actor, event("Other")).andExpect(status().is(expected));
        send(delete("/api/events/{id}", event), actor, null).andExpect(status().is(expected));
        send(post("/api/events/{id}/compos", event), actor, compo("Wild", "wild"))
                .andExpect(status().is(expected));
        send(put("/api/events/{id}/compos/{compo}", event, compo), actor, compo("Wild", "wild"))
                .andExpect(status().is(expected));
        send(delete("/api/events/{id}/compos/{compo}", event, compo), actor, null)
                .andExpect(status().is(expected));
        send(post("/api/events/{id}/compos/{compo}/entries", event, compo), actor, entry(TETRIS, 2, null))
                .andExpect(status().is(expected));
        send(put("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), actor, """
                        {"place": 2, "notes": null}""")
                .andExpect(status().is(expected));
        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), actor, null)
                .andExpect(status().is(expected));
    }

    @Test
    void anEventHasARequiredTitleOfAtMost255Characters() throws Exception {
        send(post("/api/events"), ADMIN, event(" "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.required"));
        send(post("/api/events"), ADMIN, event("x".repeat(256)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.too-long"));
        assertThat(count("SELECT count(*) FROM event")).isZero();
    }

    @Test
    void aWebsiteIsAnAbsoluteHttpAddress() throws Exception {
        for (String website : new String[] {"cc.org", "ftp://cc.org", "/party"}) {
            send(post("/api/events"), ADMIN, """
                            {"title": "CC", "kind": "demoparty", "format": null, "startDate": null, "endDate": null,
                             "year": null, "description": null, "website": "%s", "locations": []}""".formatted(website))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("event.website-invalid"));
        }
    }

    @Test
    void theDatesAreKeptAsPreciselyAsTheSourceGivesThem() throws Exception {
        String yearOnly = addEvent(event("Year only", "demoparty", null, null, null, 1995, "[]"));
        String oneDay = addEvent(event("One day", "demoparty", null, "\"1997-05-03\"", "\"1997-05-03\"", null, "[]"));
        String unknown = addEvent(event("Unknown", "competition", null, null, null, null, "[]"));
        String endOnly = addEvent(event("End only", "demoparty", null, null, "\"2001-01-02\"", 2000, "[]"));

        read("/api/events/{id}", yearOnly)
                .andExpect(jsonPath("$.year").value(1995))
                .andExpect(jsonPath("$.startDate").value(nullValue()))
                .andExpect(jsonPath("$.endDate").value(nullValue()));
        read("/api/events/{id}", oneDay)
                .andExpect(jsonPath("$.startDate").value("1997-05-03"))
                .andExpect(jsonPath("$.endDate").value("1997-05-03"));
        read("/api/events/{id}", unknown)
                .andExpect(jsonPath("$.year").value(nullValue()))
                .andExpect(jsonPath("$.startDate").value(nullValue()))
                .andExpect(jsonPath("$.endDate").value(nullValue()));
        read("/api/events/{id}", endOnly)
                .andExpect(jsonPath("$.year").value(2000))
                .andExpect(jsonPath("$.endDate").value("2001-01-02"));
    }

    @Test
    void anEndNeverPrecedesTheStart() throws Exception {
        send(post("/api/events"), ADMIN, event("CC", "demoparty", null, "\"2024-08-04\"", "\"2024-08-02\"", null, "[]"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("event.dates-reversed"))
                .andExpect(jsonPath("$.errors[0].field").value("endDate"));
        send(post("/api/events"), ADMIN, event("CC", "demoparty", null, null, "\"1999-12-31\"", 2000, "[]"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("event.dates-reversed"));
        assertThat(count("SELECT count(*) FROM event")).isZero();
    }

    @Test
    void aSeparateYearIsKeptOnlyWhileTheStartDateIsUnknown() throws Exception {
        send(post("/api/events"), ADMIN, event("CC", "demoparty", null, "\"2024-08-02\"", null, 2024, "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("event.year-with-start-date"));
    }

    @Test
    void anOnlineEventHasNoLocations() throws Exception {
        String located = "[{\"country\": \"%s\", \"city\": null, \"primary\": true}]".formatted(FINLAND);
        send(post("/api/events"), ADMIN, event("Online", "competition", "online", null, null, 2020, located))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("event.online-has-locations"))
                .andExpect(jsonPath("$.errors[0].field").value("locations"));

        String online = addEvent(event("Online", "competition", "online", null, null, 2020, "[]"));
        read("/api/events/{id}", online)
                .andExpect(jsonPath("$.format").value("online"))
                .andExpect(jsonPath("$.locations").value(empty()));
    }

    @Test
    void aPhysicalEventOrOneOfUnknownFormatMayHaveAnUnknownVenue() throws Exception {
        String physical = addEvent(event("Physical", "demoparty", "physical", null, null, 2020, "[]"));
        String unknown = addEvent(event(
                "Unknown",
                "demoparty",
                null,
                null,
                null,
                2020,
                "[{\"country\": \"%s\", \"city\": null, \"primary\": true}]".formatted(FINLAND)));

        read("/api/events/{id}", physical)
                .andExpect(jsonPath("$.format").value("physical"))
                .andExpect(jsonPath("$.locations").value(empty()));
        read("/api/events/{id}", unknown)
                .andExpect(jsonPath("$.format").value(nullValue()))
                .andExpect(jsonPath("$.locations[0].country").value("Finland"));
    }

    @Test
    void goingOnlineRemovesTheVenuesSavedWithTheFormat() throws Exception {
        String event = addEvent(event(
                "CC",
                "demoparty",
                "physical",
                null,
                null,
                2020,
                "[{\"country\": \"%s\", \"city\": \"%s\", \"primary\": true}]".formatted(FINLAND, HELSINKI)));

        send(put("/api/events/{id}", event), ADMIN, event("CC", "demoparty", "online", null, null, 2020, "[]"))
                .andExpect(status().isNoContent());

        read("/api/events/{id}", event).andExpect(jsonPath("$.locations").value(empty()));
        assertThat(count("SELECT count(*) FROM entity_location WHERE entity_type = 'EVENT'"))
                .isZero();
    }

    @Test
    void locationsOfAnEventFollowTheSharedGeographyRules() throws Exception {
        String twoPrimary =
                "[{\"country\": \"%s\", \"city\": null, \"primary\": true}, {\"country\": \"%s\", \"city\": null, \"primary\": true}]"
                        .formatted(FINLAND, SWEDEN);
        send(post("/api/events"), ADMIN, event("CC", "demoparty", "physical", null, null, 2020, twoPrimary))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("location.primary-one"));

        String gone = "[{\"country\": \"%s\", \"city\": null, \"primary\": true}]".formatted(UNKNOWN);
        send(post("/api/events"), ADMIN, event("CC", "demoparty", "physical", null, null, 2020, gone))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].field").value("locations"));
    }

    @Test
    void aCityMovedToAnotherCountryTakesTheEventsInItAlong() throws Exception {
        String event = addEvent(event(
                "CC",
                "demoparty",
                "physical",
                null,
                null,
                2020,
                "[{\"country\": \"%s\", \"city\": \"%s\", \"primary\": true}]".formatted(FINLAND, ESPOO)));

        send(put("/api/cities/{id}/country", ESPOO), ADMIN, """
                        {"countryId": "%s"}""".formatted(SWEDEN))
                .andExpect(status().isNoContent());

        read("/api/events/{id}", event)
                .andExpect(jsonPath("$.locations[0].country").value("Sweden"))
                .andExpect(jsonPath("$.locations[0].city").value("Espoo"));
        read("/api/events").andExpect(jsonPath("$.content[0].place.country").value("Sweden"));
        read("/api/geography")
                .andExpect(
                        jsonPath("$[?(@.id == '%s')].places".formatted(SWEDEN)).value(contains(1)));
    }

    @Test
    void anUnknownEventIsNotFound() throws Exception {
        read("/api/events/{id}", UNKNOWN)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("event.not-found"));
        send(put("/api/events/{id}", UNKNOWN), ADMIN, event("CC"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("event.not-found"));
        read("/api/events/{id}/results", UNKNOWN).andExpect(status().isNotFound());
    }

    @Test
    void theCatalogListsTheMostRecentEventsFirstAndUndatedOnesLast() throws Exception {
        addEvent(event("Undated", "demoparty", null, null, null, null, "[]"));
        addEvent(event("Year only", "demoparty", null, null, null, 1995, "[]"));
        addEvent(event("Spanning", "demoparty", null, "\"2023-12-30\"", "\"2024-01-02\"", null, "[]"));
        addEvent(event("End only", "competition", null, null, "\"2010-03-01\"", null, "[]"));
        addEvent(event("Online", "competition", "online", "\"2024-05-01\"", "\"2024-05-01\"", null, "[]"));
        addEvent(event(
                "Located",
                "demoparty",
                "physical",
                "\"2024-05-01\"",
                null,
                null,
                "[{\"country\": \"%s\", \"city\": \"%s\", \"primary\": false}, {\"country\": \"%s\", \"city\": null, \"primary\": true}]"
                        .formatted(FINLAND, HELSINKI, SWEDEN)));

        read("/api/events")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title")
                        .value(contains("Located", "Online", "Spanning", "End only", "Year only", "Undated")))
                .andExpect(jsonPath("$.content[0].place.country").value("Sweden"))
                .andExpect(jsonPath("$.content[0].place.city").value(nullValue()))
                .andExpect(jsonPath("$.content[1].format").value("online"))
                .andExpect(jsonPath("$.content[1].place").value(nullValue()))
                .andExpect(jsonPath("$.content[2].startDate").value("2023-12-30"))
                .andExpect(jsonPath("$.content[2].endDate").value("2024-01-02"))
                .andExpect(jsonPath("$.page.totalElements").value(6));
    }

    @Test
    void theCatalogIsBrowsedByTheYearAnEventStarted() throws Exception {
        addEvent(event("Spanning", "demoparty", null, "\"2023-12-30\"", "\"2024-01-02\"", null, "[]"));
        addEvent(event("Documented start", "demoparty", null, null, "\"2024-01-02\"", 2023, "[]"));
        addEvent(event("End only", "demoparty", null, null, "\"2024-01-02\"", null, "[]"));
        addEvent(event("Undated", "demoparty", null, null, null, null, "[]"));

        read("/api/events?year=2023")
                .andExpect(jsonPath("$.content[*].title").value(contains("Documented start", "Spanning")));
        read("/api/events?year=2024").andExpect(jsonPath("$.content[*].title").value(contains("End only")));
        read("/api/events/years")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].year").value(contains(2024, 2023)))
                .andExpect(jsonPath("$[*].events").value(contains(1, 2)));
    }

    @Test
    void theCatalogIsFilteredByKindAndOrderedByTitleWithAStableTieBreak() throws Exception {
        String first = addEvent(event("Same", "demoparty", null, null, null, 2000, "[]"));
        String second = addEvent(event("Same", "demoparty", null, null, null, 2000, "[]"));
        addEvent(event("Alpha", "demoparty", null, null, null, 1990, "[]"));
        addEvent(event("Contest", "competition", null, null, null, 2001, "[]"));
        String[] same = first.compareTo(second) < 0 ? new String[] {first, second} : new String[] {second, first};

        read("/api/events?kind=competition")
                .andExpect(jsonPath("$.content[*].title").value(contains("Contest")));
        read("/api/events?kind=demoparty&order=title")
                .andExpect(jsonPath("$.content[*].title").value(contains("Alpha", "Same", "Same")))
                .andExpect(jsonPath("$.content[1].id").value(same[0]))
                .andExpect(jsonPath("$.content[2].id").value(same[1]));
        read("/api/events?kind=demoparty")
                .andExpect(jsonPath("$.content[0].id").value(same[0]))
                .andExpect(jsonPath("$.content[1].id").value(same[1]));
        read("/api/events?size=1&page=1")
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(4));
    }

    @Test
    void anEventRunsCompoOfTheSameTypeUnderTheirOwnOfficialTitles() throws Exception {
        String event = addEvent(event("CC"));
        String tiny = idOf(send(post("/api/events/{id}/compos", event), ADMIN, """
                        {"title": "Tiny Intro", "type": "intro", "resultsUrl": "https://cc.org/results.txt"}""")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location")));
        String byte256 = addCompo(event, "256 Byte Intro", "intro");
        String untyped = addCompo(event, "Fast Music", null);
        addEntry(event, tiny, ELITE, 1);
        addEntry(event, tiny, TETRIS, 2);

        read("/api/events/{id}/results", event)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title").value(contains("256 Byte Intro", "Fast Music", "Tiny Intro")))
                .andExpect(jsonPath("$[*].id").value(contains(byte256, untyped, tiny)))
                .andExpect(jsonPath("$[*].type").value(contains("intro", null, "intro")))
                .andExpect(jsonPath("$[0].entries").value(empty()))
                .andExpect(jsonPath("$[1].entries").value(empty()))
                .andExpect(jsonPath("$[2].entries[*].software.title").value(contains("Elite", "Tetris")));
        read("/api/events/{id}/compos/{compo}", event, tiny)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tiny Intro"))
                .andExpect(jsonPath("$.type").value("intro"))
                .andExpect(jsonPath("$.resultsUrl").value("https://cc.org/results.txt"))
                .andExpect(jsonPath("$.event.id").value(event))
                .andExpect(jsonPath("$.event.title").value("CC"))
                .andExpect(jsonPath("$.canChange").value(false));
    }

    @Test
    void aCompoHasARequiredTitleAKnownTypeAndAnHttpResultsSource() throws Exception {
        String event = addEvent(event("CC"));
        send(post("/api/events/{id}/compos", event), ADMIN, compo("", "intro"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.required"));
        send(post("/api/events/{id}/compos", event), ADMIN, compo("Tiny", "teleport"))
                .andExpect(status().isBadRequest());
        send(post("/api/events/{id}/compos", event), ADMIN, """
                        {"title": "Tiny", "type": null, "resultsUrl": "results.txt"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("compo.results-url-invalid"));
        send(post("/api/events/{id}/compos", UNKNOWN), ADMIN, compo("Tiny", null))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("event.not-found"));
    }

    @Test
    void renamingOrRetypingACompoKeepsItsEntriesAndLinks() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String entry = addEntry(event, compo, ELITE, 1);

        send(put("/api/events/{id}/compos/{compo}", event, compo), ADMIN, """
                        {"title": "256 Byte Intro", "type": "intro256", "resultsUrl": "https://cc.org/r"}""").andExpect(status().isNoContent());

        read("/api/events/{id}/compos/{compo}", event, compo)
                .andExpect(jsonPath("$.title").value("256 Byte Intro"))
                .andExpect(jsonPath("$.type").value("intro256"))
                .andExpect(jsonPath("$.resultsUrl").value("https://cc.org/r"));
        read("/api/events/{id}/compos/{compo}/entries", event, compo)
                .andExpect(jsonPath("$.content[0].id").value(entry))
                .andExpect(jsonPath("$.content[0].place").value(1));
        read("/api/software/{id}/compo-entries", ELITE)
                .andExpect(jsonPath("$[0].entries[0].compo.title").value("256 Byte Intro"));
    }

    @Test
    void aCompoIsReadOnlyUnderItsOwnEvent() throws Exception {
        String event = addEvent(event("CC"));
        String other = addEvent(event("Other"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String entry = addEntry(event, compo, ELITE, 1);

        read("/api/events/{id}/compos/{compo}", other, compo)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("compo.not-found"));
        read("/api/events/{id}/compos/{compo}/entries", other, compo).andExpect(status().isNotFound());
        send(put("/api/events/{id}/compos/{compo}", other, compo), ADMIN, compo("Wild", "wild"))
                .andExpect(status().isNotFound());
        send(delete("/api/events/{id}/compos/{compo}", other, compo), ADMIN, null)
                .andExpect(status().isNotFound());
        send(post("/api/events/{id}/compos/{compo}/entries", other, compo), ADMIN, entry(TETRIS, 2, null))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("compo.not-found"));
        send(put("/api/events/{id}/compos/{compo}/entries/{entry}", other, compo, entry), ADMIN, """
                        {"place": 2, "notes": null}""")
                .andExpect(status().isNotFound());
        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", other, compo, entry), ADMIN, null)
                .andExpect(status().isNotFound());

        read("/api/events/{id}/compos/{compo}", event, compo)
                .andExpect(jsonPath("$.title").value("Tiny Intro"));
        assertThat(count("SELECT count(*) FROM compo_entry")).isEqualTo(1);
    }

    @Test
    void oneWorkKeepsAllItsResultsAcrossCompoAndEvents() throws Exception {
        String cc = addEvent(event("CC 2024", "demoparty", null, "\"2024-08-24\"", null, null, "[]"));
        String dihalt = addEvent(event("DiHalt 2025", "demoparty", null, "\"2025-01-04\"", null, null, "[]"));
        String tiny = addCompo(cc, "Tiny Intro", "intro");
        String wild = addCompo(cc, "Wild", "wild");
        String byte256 = addCompo(dihalt, "256 Byte Intro", "intro256");
        addEntry(cc, tiny, ELITE, 1);
        send(post("/api/events/{id}/compos/{compo}/entries", cc, wild), ADMIN, entry(ELITE, 3, "Party version"))
                .andExpect(status().isCreated());
        addEntry(dihalt, byte256, ELITE, null);

        read("/api/software/{id}/compo-entries", ELITE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].event.title").value(contains("DiHalt 2025", "CC 2024")))
                .andExpect(jsonPath("$[0].event.id").value(dihalt))
                .andExpect(jsonPath("$[0].event.startDate").value("2025-01-04"))
                .andExpect(jsonPath("$[0].entries[0].compo.id").value(byte256))
                .andExpect(jsonPath("$[0].entries[0].compo.title").value("256 Byte Intro"))
                .andExpect(jsonPath("$[0].entries[0].place").value(nullValue()))
                .andExpect(jsonPath("$[1].entries[*].compo.title").value(contains("Tiny Intro", "Wild")))
                .andExpect(jsonPath("$[1].entries[*].place").value(contains(1, 3)))
                .andExpect(jsonPath("$[1].entries[1].notes").value("Party version"));
        read("/api/software/{id}/compo-entries", TETRIS).andExpect(jsonPath("$").value(empty()));
        read("/api/software/{id}/compo-entries", UNKNOWN)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void resultsAreRankedWithTiesAndGapsAndUnplacedEntriesLast() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String unplaced = addEntry(event, compo, ZERO, null);
        addEntry(event, compo, TETRIS, 1);
        addEntry(event, compo, ELITE, 1);
        software(ALPHA, "Alpha", "vector");
        addEntry(event, compo, ALPHA, 4);

        read("/api/events/{id}/compos/{compo}/entries", event, compo)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].software.title").value(contains("Elite", "Tetris", "Alpha", "Zero")))
                .andExpect(jsonPath("$.content[*].place").value(contains(1, 1, 4, null)))
                .andExpect(jsonPath("$.content[0].software.id").value(ELITE.toString()))
                .andExpect(jsonPath("$.content[0].software.platform").value("Vector"))
                .andExpect(jsonPath("$.content[3].id").value(unplaced))
                .andExpect(jsonPath("$.content[3].software.platform").value("BK"));
    }

    @Test
    void theEventShowsEveryCompoWithItsWorksAsCardsRankedByPlace() throws Exception {
        String event = addEvent(event("CC"));
        String tiny = addCompo(event, "Tiny Intro", "intro");
        String wild = addCompo(event, "Wild", "wild");
        UUID shot = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO software_screenshot (software_id, position, id, format, file_name, size) VALUES (?, 0, ?, 'a7h', 'shot.a7h', 8192)",
                ELITE,
                shot);
        jdbc.update("UPDATE software SET release_year = 1985 WHERE id = ?", ELITE);
        String unplaced = addEntry(event, tiny, ZERO, null);
        addEntry(event, tiny, TETRIS, 1);
        send(post("/api/events/{id}/compos/{compo}/entries", event, tiny), ADMIN, entry(ELITE, 1, "Party version"))
                .andExpect(status().isCreated());
        software(ALPHA, "Alpha", "vector");
        addEntry(event, tiny, ALPHA, 4);
        addEntry(event, wild, ZERO, 2);

        read("/api/events/{id}/results", event)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(contains(tiny, wild)))
                .andExpect(
                        jsonPath("$[0].entries[*].software.title").value(contains("Elite", "Tetris", "Alpha", "Zero")))
                .andExpect(jsonPath("$[0].entries[*].place").value(contains(1, 1, 4, null)))
                .andExpect(jsonPath("$[0].entries[0].notes").value("Party version"))
                .andExpect(jsonPath("$[0].entries[3].id").value(unplaced))
                .andExpect(jsonPath("$[0].entries[0].software.id").value(ELITE.toString()))
                .andExpect(jsonPath("$[0].entries[0].software.releaseDate").value("1985"))
                .andExpect(
                        jsonPath("$[0].entries[0].software.screenshots[0].id").value(shot.toString()))
                .andExpect(
                        jsonPath("$[0].entries[0].software.screenshots[0].url").value("/api/screenshots/a7h/" + shot))
                .andExpect(jsonPath("$[0].entries[0].software.madeBy").value(empty()))
                .andExpect(jsonPath("$[0].entries[0].software.rating").value(0.0))
                .andExpect(jsonPath("$[0].entries[0].software.votesAmount").value(0))
                .andExpect(jsonPath("$[1].entries[*].software.title").value(contains("Zero")))
                .andExpect(jsonPath("$[1].entries[0].place").value(2));
        read("/api/events/{id}/results", UNKNOWN)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("event.not-found"));
    }

    @Test
    void aPlaceIsAPositiveNumber() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        for (int place : new int[] {0, -1}) {
            enter(event, compo, ELITE, place)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("compo.place-invalid"));
        }
        assertThat(count("SELECT count(*) FROM compo_entry")).isZero();
    }

    @Test
    void aWorkEntersACompoOnceAndARepeatedEntryChangesNothing() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        send(post("/api/events/{id}/compos/{compo}/entries", event, compo), ADMIN, entry(ELITE, 1, "Final"))
                .andExpect(status().isCreated());

        send(post("/api/events/{id}/compos/{compo}/entries", event, compo), ADMIN, entry(ELITE, 5, "Again"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("compo.entry-duplicate"))
                .andExpect(jsonPath("$.errors[0].field").value("software"));

        read("/api/events/{id}/compos/{compo}/entries", event, compo)
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].place").value(1))
                .andExpect(jsonPath("$.content[0].notes").value("Final"));
    }

    @Test
    void anEntryLinksWorkOfTheArchive() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        enter(event, compo, UNKNOWN, 1)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("compo.software-unknown"))
                .andExpect(jsonPath("$.errors[0].field").value("software"));
    }

    @Test
    void anEntryIsCorrectedAndRemovedRowByRow() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String other = addCompo(event, "Wild", "wild");
        String elite = addEntry(event, compo, ELITE, 1);
        String tetris = addEntry(event, compo, TETRIS, 2);

        send(put("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, elite), ADMIN, """
                        {"place": null, "notes": "Disqualified"}""")
                .andExpect(status().isNoContent());
        send(put("/api/events/{id}/compos/{compo}/entries/{entry}", event, other, elite), ADMIN, """
                        {"place": 3, "notes": null}""")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("compo.entry-not-found"));
        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, tetris), ADMIN, null)
                .andExpect(status().isNoContent());

        read("/api/events/{id}/compos/{compo}/entries", event, compo)
                .andExpect(jsonPath("$.content[*].id").value(contains(elite)))
                .andExpect(jsonPath("$.content[0].place").value(nullValue()))
                .andExpect(jsonPath("$.content[0].notes").value("Disqualified"));
        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, tetris), ADMIN, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("compo.entry-not-found"));
    }

    @Test
    void anEmptyEventAndAnEmptyCompoStayBrowsable() throws Exception {
        String event = addEvent(event("Future party", "demoparty", null, "\"2027-08-01\"", null, null, "[]"));
        read("/api/events/{id}/results", event)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(empty()));
        String compo = addCompo(event, "Tiny Intro", "intro");
        read("/api/events/{id}/results", event)
                .andExpect(jsonPath("$[0].id").value(compo))
                .andExpect(jsonPath("$[0].entries").value(empty()));
        read("/api/events/{id}/compos/{compo}/entries", event, compo)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void onlyAnEmptyCompoAndAnEventWithoutCompoAreDeleted() throws Exception {
        String event = addEvent(event(
                "CC",
                "demoparty",
                "physical",
                null,
                null,
                2020,
                "[{\"country\": \"%s\", \"city\": \"%s\", \"primary\": true}]".formatted(FINLAND, HELSINKI)));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String entry = addEntry(event, compo, ELITE, 1);

        send(delete("/api/events/{id}/compos/{compo}", event, compo), ADMIN, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("compo.has-entries"));
        send(delete("/api/events/{id}", event), ADMIN, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("event.has-compos"));

        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), ADMIN, null)
                .andExpect(status().isNoContent());
        send(delete("/api/events/{id}/compos/{compo}", event, compo), ADMIN, null)
                .andExpect(status().isNoContent());
        send(delete("/api/events/{id}", event), ADMIN, null).andExpect(status().isNoContent());

        read("/api/events/{id}", event).andExpect(status().isNotFound());
        assertThat(count("SELECT count(*) FROM entity_location WHERE entity_type = 'EVENT'"))
                .isZero();
        assertThat(count("SELECT count(*) FROM city WHERE id = ?", HELSINKI)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM software WHERE id = ?", ELITE)).isEqualTo(1);
    }

    @Test
    void softwareWithResultsIsNotDeletedUntilTheResultsAreRemoved() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        String entry = addEntry(event, compo, ELITE, 1);

        send(delete("/api/software/{id}", ELITE), ADMIN, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("software.has-compo-entries"));

        assertThat(count("SELECT count(*) FROM software WHERE id = ?", ELITE)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM software_release WHERE id = ? AND archive_id IS NOT NULL", ELITE_DISK))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM compo_entry")).isEqualTo(1);

        send(delete("/api/events/{id}/compos/{compo}/entries/{entry}", event, compo, entry), ADMIN, null)
                .andExpect(status().isNoContent());
        send(delete("/api/software/{id}", ELITE), ADMIN, null).andExpect(status().isNoContent());
    }

    @Test
    void entriesOfACompoComeInPages() throws Exception {
        String event = addEvent(event("CC"));
        String compo = addCompo(event, "Tiny Intro", "intro");
        addEntry(event, compo, ELITE, 1);
        addEntry(event, compo, TETRIS, 2);
        addEntry(event, compo, ZERO, 3);

        read("/api/events/{id}/compos/{compo}/entries?size=2&page=1", event, compo)
                .andExpect(jsonPath("$.content[*].software.title").value(contains("Zero")))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }
}
