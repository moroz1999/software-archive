package com.archive.backend.publicapi.web;

import static com.archive.backend.publicapi.PublicApiRows.ADDED_AT;
import static com.archive.backend.publicapi.PublicApiRows.ADDED_BY_NAME;
import static com.archive.backend.publicapi.PublicApiRows.GAMES;
import static com.archive.backend.publicapi.PublicApiRows.group;
import static com.archive.backend.publicapi.PublicApiRows.label;
import static com.archive.backend.publicapi.PublicApiRows.origin;
import static com.archive.backend.publicapi.PublicApiRows.person;
import static com.archive.backend.publicapi.PublicApiRows.release;
import static com.archive.backend.publicapi.PublicApiRows.software;
import static com.archive.backend.publicapi.PublicApiRows.userActivity;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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

/** Software as the public API gives it to any outside reader, without signing in (docs/features/public-api.md). */
@IntegrationTest
@Transactional
@Rollback
class PublicSoftwareIT {

    private static final UUID ELITE = id(1);
    private static final UUID TETRIS = id(2);
    private static final UUID ZERO = id(3);
    private static final UUID COLLECTION = id(4);
    private static final UUID ELITE_DISK = id(11);
    private static final UUID BELL = id(21);
    private static final UUID FIREBIRD = id(22);
    private static final UUID ACORNSOFT = id(23);
    private static final UUID COVER = id(31);
    private static final UUID SHOT = id(32);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return PublicApiRows.id("00b1", n);
    }

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        software(jdbc, TETRIS, "Tetris", "vector");
        software(jdbc, ELITE, "Elite", "vector");
        software(jdbc, ZERO, "Zero", "bk");
        software(jdbc, COLLECTION, "Best of 1987", "vector");
        jdbc.update("""
                UPDATE software SET description = 'Space trading', instructions = 'Press SPACE',
                       release_year = 1987, release_day = '1987-05-03', preservation = 'donationware',
                       lineage_kind = 'port', lineage_reliability = 'reliable',
                       lineage_rework = '{new-levels-added}', lineage_source = 'BBC Micro'
                WHERE id = ?""", ELITE);
        jdbc.update(
                "INSERT INTO software_alternative_titles (software_id, title, lang_code) VALUES (?, 'Элита', 'ru')",
                ELITE);
        jdbc.update("INSERT INTO software_languages (software_id, language) VALUES (?, 'ru')", ELITE);
        jdbc.update("INSERT INTO software_hardware (software_id, hardware_code) VALUES (?, 'ay8910')", ELITE);
        jdbc.update("INSERT INTO software_category (software_id, category_id) VALUES (?, ?)", ELITE, GAMES);
        jdbc.update(
                "INSERT INTO software_links (software_id, url, type) VALUES (?, 'https://elite.example', 'homepage')",
                ELITE);
        jdbc.update("INSERT INTO software_compilation_item (compilation_id, item_id) VALUES (?, ?)", COLLECTION, ELITE);
        person(jdbc, BELL, "Ian Bell");
        group(jdbc, ACORNSOFT, "Acornsoft");
        label(jdbc, FIREBIRD, "Firebird", null, null, false);
        jdbc.update(
                "INSERT INTO software_contribution (software_id, person_id, role_codes) VALUES (?, ?, '{code}')",
                ELITE,
                BELL);
        jdbc.update(
                "INSERT INTO software_contribution (software_id, group_id, role_codes) VALUES (?, ?, '{developer}')",
                ELITE,
                ACORNSOFT);
        jdbc.update(
                "INSERT INTO software_contribution (software_id, label_id, role_codes) VALUES (?, ?, '{publisher}')",
                ELITE,
                FIREBIRD);
        jdbc.update("""
                INSERT INTO software_screenshot (software_id, position, id, format, file_name, size, gallery)
                VALUES (?, 0, ?, 'png', 'title.png', 1200, 'screenshots'),
                       (?, 1, ?, 'jpeg', 'box.jpg', 3400, 'covers')""", ELITE, SHOT, ELITE, COVER);
        release(jdbc, ELITE_DISK, ELITE, "Elite disk", "original");
        jdbc.update("UPDATE software_release SET version = '1.1', release_year = 1988 WHERE id = ?", ELITE_DISK);
        origin(jdbc, "SOFTWARE", ELITE, "1001");
        userActivity(jdbc, ELITE);
    }

    @Test
    void listsAllSoftwareByIdPageByPageWithoutSigningIn() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE.toString(), TETRIS.toString())))
                .andExpect(jsonPath("$.content[0].title").value("Elite"))
                .andExpect(jsonPath("$.content[0].platform").value("vector"))
                .andExpect(jsonPath("$.content[0].releaseDate").value("1987-05-03"))
                .andExpect(jsonPath("$.content[0].addedAt").value(ADDED_AT.toString()))
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/api/public/v1/software").param("size", "2").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ZERO.toString(), COLLECTION.toString())));
    }

    @Test
    void listsOnlySoftwareOfThePlatformAskedFor() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("platform", "bk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ZERO.toString())));
    }

    @Test
    void refusesAPlatformTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("platform", "zx"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("platform.unknown"));
    }

    @Test
    void refusesAPageOfMoreThanAHundredEntries() throws Exception {
        mvc.perform(get("/api/public/v1/software").param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    void givesEverythingTheArchiveKnowsAboutSoftwareWithNamesInEveryLanguage() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ELITE.toString()))
                .andExpect(jsonPath("$.title").value("Elite"))
                .andExpect(jsonPath("$.alternativeTitles[0].title").value("Элита"))
                .andExpect(jsonPath("$.alternativeTitles[0].language").value("ru"))
                .andExpect(jsonPath("$.languages").value(contains("ru")))
                .andExpect(jsonPath("$.description").value("Space trading"))
                .andExpect(jsonPath("$.instructions").value("Press SPACE"))
                .andExpect(jsonPath("$.releaseDate").value("1987-05-03"))
                .andExpect(jsonPath("$.preservation").value("donationware"))
                .andExpect(jsonPath("$.platform.code").value("vector"))
                .andExpect(jsonPath("$.platform.names.en").value("Vector"))
                .andExpect(jsonPath("$.platform.names.ru").value("Вектор"))
                .andExpect(jsonPath("$.hardware[0].code").value("ay8910"))
                .andExpect(jsonPath("$.hardware[0].names.en").value("AY-3-8910"))
                .andExpect(jsonPath("$.categories[0].id").value(GAMES.toString()))
                .andExpect(jsonPath("$.categories[0].names.en").value("Games"))
                .andExpect(jsonPath("$.categories[0].names.ru").value("Игры"))
                .andExpect(jsonPath("$.links[0].url").value("https://elite.example"))
                .andExpect(jsonPath("$.links[0].type").value("homepage"))
                .andExpect(jsonPath("$.lineage.kind").value("port"))
                .andExpect(jsonPath("$.lineage.reliability").value("reliable"))
                .andExpect(jsonPath("$.lineage.rework").value(contains("new-levels-added")))
                .andExpect(jsonPath("$.lineage.source").value("BBC Micro"))
                .andExpect(jsonPath("$.origins[0].origin").value("zx.example"))
                .andExpect(jsonPath("$.origins[0].externalId").value("1001"))
                .andExpect(jsonPath("$.origins[0].url").value("https://zx.example/1001"))
                .andExpect(jsonPath("$.compilations[0].id").value(COLLECTION.toString()))
                .andExpect(jsonPath("$.compilations[0].title").value("Best of 1987"))
                .andExpect(jsonPath("$.addedAt").value(ADDED_AT.toString()));
    }

    @Test
    void givesEveryoneCreditedOnSoftwareByTheirIdsAndRoles() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.credits[*].type").value(containsInAnyOrder("person", "group", "label")))
                .andExpect(jsonPath("$.credits[?(@.type == 'person')].id").value(contains(BELL.toString())))
                .andExpect(jsonPath("$.credits[?(@.type == 'person')].name").value(contains("Ian Bell")))
                .andExpect(jsonPath("$.credits[?(@.type == 'person')].roles[0]").value(contains("code")))
                .andExpect(jsonPath("$.credits[?(@.type == 'group')].id").value(contains(ACORNSOFT.toString())))
                .andExpect(jsonPath("$.credits[?(@.type == 'group')].roles[0]").value(contains("developer")))
                .andExpect(jsonPath("$.credits[?(@.type == 'label')].id").value(contains(FIREBIRD.toString())))
                .andExpect(jsonPath("$.credits[?(@.type == 'label')].name").value(contains("Firebird")));
    }

    @Test
    void givesThePicturesOfEveryGalleryWithWhereToDownloadThem() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pictures[*].id").value(contains(SHOT.toString(), COVER.toString())))
                .andExpect(jsonPath("$.pictures[0].gallery").value("screenshots"))
                .andExpect(jsonPath("$.pictures[0].format").value("png"))
                .andExpect(jsonPath("$.pictures[0].fileName").value("title.png"))
                .andExpect(jsonPath("$.pictures[0].size").value(1200))
                .andExpect(jsonPath("$.pictures[0].url").value("/api/screenshots/png/" + SHOT))
                .andExpect(jsonPath("$.pictures[0].originalUrl").value("/api/screenshots/" + SHOT))
                .andExpect(jsonPath("$.pictures[1].gallery").value("covers"));
    }

    @Test
    void givesTheManualsInTheirOrderWithWhereToDownloadThem() throws Exception {
        UUID manual = UUID.fromString("00000000-0000-0000-0077-000000000001");
        UUID readme = UUID.fromString("00000000-0000-0000-0077-000000000002");
        jdbc.update("""
                INSERT INTO software_manual (software_id, position, id, format, file_name, size)
                VALUES (?, 0, ?, 'pdf', 'Elite.pdf', 52000),
                       (?, 1, ?, 'txt', 'readme.txt', 800)""", ELITE, manual, ELITE, readme);

        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manuals[*].id").value(contains(manual.toString(), readme.toString())))
                .andExpect(jsonPath("$.manuals[0].format").value("pdf"))
                .andExpect(jsonPath("$.manuals[0].fileName").value("Elite.pdf"))
                .andExpect(jsonPath("$.manuals[0].size").value(52000))
                .andExpect(jsonPath("$.manuals[0].url").value("/api/manuals/" + manual));
    }

    @Test
    void givesTheReleasesAndTheProgramsOfSoftware() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.releases[0].id").value(ELITE_DISK.toString()))
                .andExpect(jsonPath("$.releases[0].title").value("Elite disk"))
                .andExpect(jsonPath("$.releases[0].version").value("1.1"))
                .andExpect(jsonPath("$.releases[0].type").value("original"))
                .andExpect(jsonPath("$.releases[0].releaseDate").value("1988"));

        mvc.perform(get("/api/public/v1/software/{id}", COLLECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compilationItems[0].id").value(ELITE.toString()))
                .andExpect(jsonPath("$.compilationItems[0].title").value("Elite"));
    }

    @Test
    void neverTellsAboutUsersTheirVotesOrComments() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", ELITE))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(ADDED_BY_NAME))))
                .andExpect(content()
                        .string(not(containsString(TestActors.ADMIN_ID.value().toString()))))
                .andExpect(content().string(not(containsString("Great game"))))
                .andExpect(jsonPath("$.added").doesNotExist())
                .andExpect(jsonPath("$.addedBy").doesNotExist())
                .andExpect(jsonPath("$.canChange").doesNotExist())
                .andExpect(jsonPath("$.rating").doesNotExist())
                .andExpect(jsonPath("$.votes").doesNotExist())
                .andExpect(jsonPath("$.comments").doesNotExist());
    }

    @Test
    void answersNotFoundForSoftwareTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void refusesAnIdThatIsNoId() throws Exception {
        mvc.perform(get("/api/public/v1/software/{id}", "elite")).andExpect(status().isBadRequest());
    }
}
