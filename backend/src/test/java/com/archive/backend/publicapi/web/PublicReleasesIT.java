package com.archive.backend.publicapi.web;

import static com.archive.backend.publicapi.PublicApiRows.ADDED_AT;
import static com.archive.backend.publicapi.PublicApiRows.ADDED_BY_NAME;
import static com.archive.backend.publicapi.PublicApiRows.label;
import static com.archive.backend.publicapi.PublicApiRows.release;
import static com.archive.backend.publicapi.PublicApiRows.software;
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
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Releases as the public API gives them, with the structure of their archives that online emulators start them from
 * (docs/features/public-api.md).
 */
@IntegrationTest
@Transactional
@Rollback
class PublicReleasesIT {

    private static final UUID ELITE = id(1);
    private static final UUID ZERO = id(2);
    private static final UUID ELITE_DISK = id(11);
    private static final UUID ELITE_TAPE = id(12);
    private static final UUID ZERO_TAPE = id(13);
    private static final UUID ARCHIVE = id(21);
    private static final UUID ROOT = id(31);
    private static final UUID GAMES_DIR = id(32);
    private static final UUID ROM = id(33);
    private static final UUID FIREBIRD = id(41);
    private static final UUID SHOT = id(51);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return PublicApiRows.id("00b2", n);
    }

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        software(jdbc, ELITE, "Elite", "vector");
        software(jdbc, ZERO, "Zero", "bk");
        release(jdbc, ELITE_TAPE, ELITE, null, "rerelease");
        release(jdbc, ELITE_DISK, ELITE, "Elite disk", "original");
        release(jdbc, ZERO_TAPE, ZERO, null, "crack");
        jdbc.update("""
                UPDATE software_release SET version = '1.1', release_year = 1988, release_day = '1988-02-01',
                       description = 'The disk version', archive_id = ?, archive_file_name = 'elite.zip',
                       archive_size = 4096
                WHERE id = ?""", ARCHIVE, ELITE_DISK);
        jdbc.update(
                "INSERT INTO software_release_hardware (release_id, hardware_code) VALUES (?, 'ay8910')", ELITE_DISK);
        label(jdbc, FIREBIRD, "Firebird", null, null, false);
        jdbc.update(
                "INSERT INTO software_release_contribution (release_id, label_id, role_codes) VALUES (?, ?, '{release}')",
                ELITE_DISK,
                FIREBIRD);
        jdbc.update("""
                INSERT INTO software_release_screenshot (release_id, position, id, format, file_name, size)
                VALUES (?, 0, ?, 'v6c', 'ELITE.v6c', 16384)""", ELITE_DISK, SHOT);
        file(ROOT, null, "elite.zip", 0, "0123456789abcdef0123456789abcdef", false, false);
        file(GAMES_DIR, ROOT, "games", 0, null, true, false);
        file(ROM, GAMES_DIR, "ELITE.ROM", 0, "fedcba9876543210fedcba9876543210", false, true);
    }

    private void file(
            UUID id,
            @Nullable UUID parent,
            String name,
            int position,
            @Nullable String md5,
            boolean directory,
            boolean executable) {
        jdbc.update("""
                INSERT INTO release_file (id, release_id, parent_id, file_name, position, md5, directory, executable)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""", id, ELITE_DISK, parent, name, position, md5, directory, executable);
    }

    @Test
    void listsAllReleasesByIdPageByPage() throws Exception {
        mvc.perform(get("/api/public/v1/releases").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE_DISK.toString(), ELITE_TAPE.toString())))
                .andExpect(jsonPath("$.content[0].softwareId").value(ELITE.toString()))
                .andExpect(jsonPath("$.content[0].title").value("Elite disk"))
                .andExpect(jsonPath("$.content[0].version").value("1.1"))
                .andExpect(jsonPath("$.content[0].type").value("original"))
                .andExpect(jsonPath("$.content[0].releaseDate").value("1988-02-01"))
                .andExpect(jsonPath("$.content[0].addedAt").value(ADDED_AT.toString()))
                .andExpect(jsonPath("$.content[1].title").value(nullValue()))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void listsOnlyReleasesOfTheSoftwareOrThePlatformAskedFor() throws Exception {
        mvc.perform(get("/api/public/v1/releases").param("software", ZERO.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ZERO_TAPE.toString())));

        mvc.perform(get("/api/public/v1/releases").param("platform", "vector"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(contains(ELITE_DISK.toString(), ELITE_TAPE.toString())));
    }

    @Test
    void refusesAPlatformTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/releases").param("platform", "zx"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("platform.unknown"));
    }

    @Test
    void refusesAPageOfMoreThanAHundredEntries() throws Exception {
        mvc.perform(get("/api/public/v1/releases").param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    void givesEverythingTheArchiveKnowsAboutARelease() throws Exception {
        mvc.perform(get("/api/public/v1/releases/{id}", ELITE_DISK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ELITE_DISK.toString()))
                .andExpect(jsonPath("$.software.id").value(ELITE.toString()))
                .andExpect(jsonPath("$.software.title").value("Elite"))
                .andExpect(jsonPath("$.title").value("Elite disk"))
                .andExpect(jsonPath("$.version").value("1.1"))
                .andExpect(jsonPath("$.type").value("original"))
                .andExpect(jsonPath("$.releaseDate").value("1988-02-01"))
                .andExpect(jsonPath("$.description").value("The disk version"))
                .andExpect(jsonPath("$.hardware[0].code").value("ay8910"))
                .andExpect(jsonPath("$.hardware[0].names.en").value("AY-3-8910"))
                .andExpect(jsonPath("$.credits[0].type").value("label"))
                .andExpect(jsonPath("$.credits[0].id").value(FIREBIRD.toString()))
                .andExpect(jsonPath("$.credits[0].name").value("Firebird"))
                .andExpect(jsonPath("$.credits[0].roles").value(contains("release")))
                .andExpect(jsonPath("$.pictures[0].id").value(SHOT.toString()))
                .andExpect(jsonPath("$.pictures[0].format").value("v6c"))
                .andExpect(jsonPath("$.pictures[0].fileName").value("ELITE.v6c"))
                .andExpect(jsonPath("$.pictures[0].size").value(16384))
                .andExpect(jsonPath("$.pictures[0].url").value("/api/screenshots/v6c/" + SHOT))
                .andExpect(jsonPath("$.pictures[0].originalUrl").value("/api/screenshots/" + SHOT))
                .andExpect(jsonPath("$.addedAt").value(ADDED_AT.toString()))
                .andExpect(content().string(not(containsString(ADDED_BY_NAME))))
                .andExpect(jsonPath("$.addedBy").doesNotExist())
                .andExpect(jsonPath("$.canChange").doesNotExist());
    }

    @Test
    void givesTheArchiveOfAReleaseWithEveryFileInItAndWhereToDownloadIt() throws Exception {
        String release = "/api/software/" + ELITE + "/releases/" + ELITE_DISK;
        mvc.perform(get("/api/public/v1/releases/{id}", ELITE_DISK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archive.fileName").value("elite.zip"))
                .andExpect(jsonPath("$.archive.size").value(4096))
                .andExpect(jsonPath("$.archive.url").value(release + "/archive"))
                .andExpect(jsonPath("$.files.id").value(ROOT.toString()))
                .andExpect(jsonPath("$.files.name").value("elite.zip"))
                .andExpect(jsonPath("$.files.directory").value(false))
                .andExpect(jsonPath("$.files.md5").value("0123456789abcdef0123456789abcdef"))
                .andExpect(jsonPath("$.files.contentUrl").value(release + "/files/" + ROOT + "/content"))
                .andExpect(jsonPath("$.files.children[0].name").value("games"))
                .andExpect(jsonPath("$.files.children[0].directory").value(true))
                .andExpect(jsonPath("$.files.children[0].md5").value(nullValue()))
                .andExpect(jsonPath("$.files.children[0].contentUrl").value(nullValue()))
                .andExpect(jsonPath("$.files.children[0].children[0].id").value(ROM.toString()))
                .andExpect(jsonPath("$.files.children[0].children[0].name").value("ELITE.ROM"))
                .andExpect(
                        jsonPath("$.files.children[0].children[0].executable").value(true))
                .andExpect(
                        jsonPath("$.files.children[0].children[0].unreadable").value(false))
                .andExpect(jsonPath("$.files.children[0].children[0].md5").value("fedcba9876543210fedcba9876543210"))
                .andExpect(jsonPath("$.files.children[0].children[0].contentUrl")
                        .value(release + "/files/" + ROM + "/content"));
    }

    @Test
    void givesNoArchiveAndNoFilesForAReleaseWithoutAnArchive() throws Exception {
        mvc.perform(get("/api/public/v1/releases/{id}", ELITE_TAPE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.archive").value(nullValue()))
                .andExpect(jsonPath("$.files").value(nullValue()));
    }

    @Test
    void answersNotFoundForAReleaseTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/releases/{id}", id(99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("release.not-found"));
    }

    @Test
    void refusesAnIdThatIsNoId() throws Exception {
        mvc.perform(get("/api/public/v1/releases/{id}", "disk")).andExpect(status().isBadRequest());
    }
}
