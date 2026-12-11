package com.archive.backend.importer.app;

import static com.archive.backend.importer.infra.FakeSourceHttp.list;
import static com.archive.backend.importer.infra.FakeSourceHttp.page;
import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.TestcontainersConfiguration;
import com.archive.backend.TypesenseTestConfiguration;
import com.archive.backend.importer.domain.ImportSummary;
import com.archive.backend.importer.domain.Importer;
import com.archive.backend.importer.domain.run.ImportRun;
import com.archive.backend.importer.domain.run.ImportRunId;
import com.archive.backend.importer.domain.run.ImportRunRepository;
import com.archive.backend.importer.domain.run.ImportScope;
import com.archive.backend.importer.domain.vektor.VektorSection;
import com.archive.backend.importer.infra.FakeSourceHttp;
import com.archive.backend.importer.read.ImportRunAddedEntry;
import com.archive.backend.importer.read.ImportRunAuthorEntry;
import com.archive.backend.importer.read.ImportRunDownloadedEntry;
import com.archive.backend.importer.read.ImportRunFailedEntry;
import com.archive.backend.importer.read.ImportRunKnownEntry;
import com.archive.backend.importer.read.ImportRunListReadEntry;
import com.archive.backend.importer.read.ImportRunLogEntry;
import com.archive.backend.importer.read.ImportRunLogLine;
import com.archive.backend.importer.read.ImportRunReadRepository;
import com.archive.backend.importer.read.ImportRunReport;
import com.archive.backend.importer.read.ImportRunSkippedEntry;
import com.archive.backend.software.app.DeleteSoftwareCommand;
import com.archive.backend.software.app.DeleteSoftwareHandler;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.TestActors;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The import of vektor-06c.ru against pages the site served, through the use cases of the archive; every program
 * commits for real (docs/features/vektor-import.md).
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, TypesenseTestConfiguration.class, ImportVektorIT.Site.class})
class ImportVektorIT {

    private static final String CATALOG = "https://vektor-06c.ru/programmnoe-obespechenie/";
    private static final String WHOLE = CATALOG + "?PAGEN_2=1";
    private static final String OS = CATALOG + "operatsionnye-sistemy/";

    private static final String JOE_BLADE = "/programmnoe-obespechenie/arkadnye-igry/joe-blade-/";
    private static final String MICRODOS =
            "/programmnoe-obespechenie/operatsionnye-sistemy/mikrodos-3-1-bios-3-11-f-11/";
    private static final String CPM = "/programmnoe-obespechenie/operatsionnye-sistemy/cpm-59/";
    private static final String BOLDBIOS = "/programmnoe-obespechenie/operatsionnye-sistemy/boldbios/";
    private static final String CPM_ARCHIVE_PAGE = "https://vektor-06c.ru" + CPM;
    private static final String OS_PAGE_2 = "/programmnoe-obespechenie/operatsionnye-sistemy/?PAGEN_1=2";

    private static final UUID ARCADE = UUID.fromString("8536e450-1fc7-5985-9cd2-97b499713a67");
    private static final UUID KNOWN_AUTHOR = UUID.fromString("00000000-0000-0000-00ee-000000000001");

    @TestConfiguration(proxyBeanMethods = false)
    static class Site {
        @Bean
        @Primary
        FakeSourceHttp fakeSourceHttp() {
            return new FakeSourceHttp();
        }
    }

    @Autowired
    private ImportVektorHandler handler;

    @Autowired
    private FakeSourceHttp http;

    @Autowired
    private DeleteSoftwareHandler deleteSoftware;

    @Autowired
    private ImportRunRepository runs;

    @Autowired
    private ImportRunReadRepository reports;

    @Autowired
    private JdbcTemplate jdbc;

    /**
     * When the last run of the test started. Each run starts a second after the one before, not by the clock: the
     * latest report is the run started last, and the clock of a busy machine may give two runs one moment or turn back.
     */
    private Instant started = Instant.now();

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM software WHERE added_by = ?", Importer.ID.value());
        jdbc.update("DELETE FROM label WHERE id IN (SELECT entity_id FROM external_origin WHERE kind = 'LABEL')");
        jdbc.update("DELETE FROM external_origin");
        jdbc.update("DELETE FROM person WHERE id = ?", KNOWN_AUTHOR);
        jdbc.update("DELETE FROM import_run");
        http.clear();
    }

    @Test
    void addsAProgramAsSoftwareWithItsOneRelease() {
        servePrograms();
        http.serve(WHOLE, list("892", JOE_BLADE));

        assertThat(run(null)).isEqualTo(new ImportSummary(1, 0, 0, 0));

        Map<String, Object> software = jdbc.queryForMap(
                "SELECT id, description, release_year, platform_code, added_by FROM software WHERE title = 'Joe Blade'");
        UUID id = (UUID) software.get("id");
        assertThat((String) software.get("description")).startsWith("Игроку предстоит управлять персонажем");
        assertThat(software.get("release_year")).isEqualTo(1987);
        assertThat(software.get("platform_code")).isEqualTo("vector");
        assertThat(software.get("added_by")).isEqualTo(Importer.ID.value());
        assertThat(jdbc.queryForList(
                        "SELECT hardware_code FROM software_hardware WHERE software_id = ?", String.class, id))
                .containsExactly("vector06c");
        assertThat(jdbc.queryForList("SELECT category_id FROM software_category WHERE software_id = ?", UUID.class, id))
                .containsExactly(ARCADE);

        Map<String, Object> release = jdbc.queryForMap(
                "SELECT type, release_year, archive_file_name, added_by FROM software_release WHERE software_id = ?",
                id);
        assertThat(release.get("type")).isEqualTo("original");
        assertThat(release.get("release_year")).isEqualTo(2026);
        assertThat(release.get("archive_file_name")).isNotNull();
        assertThat(release.get("added_by")).isEqualTo(Importer.ID.value());

        assertThat(jdbc.queryForObject(
                        "SELECT format FROM software_screenshot WHERE software_id = ?", String.class, id))
                .isEqualTo("jpeg");
        assertThat(jdbc.queryForObject(
                        "SELECT entity_id FROM external_origin"
                                + " WHERE origin = 'vektor-06c.ru' AND kind = 'SOFTWARE' AND external_id = '892'",
                        UUID.class))
                .isEqualTo(id);
        assertThat(jdbc.queryForObject(
                        "SELECT url FROM external_origin WHERE kind = 'SOFTWARE' AND external_id = '892'",
                        String.class))
                .isEqualTo("https://vektor-06c.ru" + JOE_BLADE);
    }

    @Test
    void creditsEachAuthorAsALabelOfNobodyWithAnUnknownRole() {
        servePrograms();
        http.serve(WHOLE, list("754", MICRODOS, "892", JOE_BLADE));

        run(null);

        assertThat(credits("МикроДОС 3.1 (BIOS 3.11.F.11)")).containsExactly("Филиппов Е.В.:{unknown}");
        assertThat(credits("Joe Blade")).containsExactly("Colin Swinbourne / Никита Зимин:{unknown}");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM label l JOIN external_origin o ON o.entity_id = l.id"
                                + " WHERE o.kind = 'LABEL' AND l.person_id IS NULL AND l.group_id IS NULL",
                        Integer.class))
                .isEqualTo(2);
    }

    @Test
    void creditsAnImportedNameDirectlyToThePersonItBecame() {
        jdbc.update(
                "INSERT INTO person (id, real_name, added_by) VALUES (?, 'Colin Swinbourne / Никита Зимин', ?)",
                KNOWN_AUTHOR,
                Importer.ID.value());
        jdbc.update(
                "INSERT INTO external_origin (origin, kind, external_id, entity_id)"
                        + " VALUES ('vektor-06c.ru', 'AUTHOR', 'Colin Swinbourne / Никита Зимин', ?)",
                KNOWN_AUTHOR);
        servePrograms();
        http.serve(WHOLE, list("892", JOE_BLADE));

        run(null);

        assertThat(jdbc.queryForObject(
                        "SELECT c.person_id FROM software_contribution c"
                                + " JOIN software s ON s.id = c.software_id WHERE s.title = 'Joe Blade'",
                        UUID.class))
                .isEqualTo(KNOWN_AUTHOR);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM label WHERE name = 'Colin Swinbourne / Никита Зимин'", Integer.class))
                .isZero();
    }

    @Test
    void tellsTheStorageByTheFilesOfTheArchive() {
        servePrograms();
        http.serve(OS, list("753", CPM, "763", BOLDBIOS));

        run(new VektorSection("operatsionnye-sistemy"));

        assertThat(releaseHardware("CPM-59")).containsExactly("tape");
        assertThat(releaseHardware("BoldBIOS")).isEmpty();
    }

    @Test
    void leavesOutThePictureThatSaysThereIsNoScreenshot() {
        servePrograms();
        http.serve(OS, list("763", BOLDBIOS));

        run(new VektorSection("operatsionnye-sistemy"));

        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_screenshot sc JOIN software s ON s.id = sc.software_id"
                                + " WHERE s.added_by = ?",
                        Integer.class,
                        Importer.ID.value()))
                .isZero();
    }

    @Test
    void takesEachProgramOnceHoweverOftenItRuns() {
        servePrograms();
        http.serve(OS, list("754", MICRODOS, "753", CPM));
        VektorSection command = new VektorSection("operatsionnye-sistemy");

        assertThat(run(command)).isEqualTo(new ImportSummary(2, 0, 0, 0));
        assertThat(run(command)).isEqualTo(new ImportSummary(0, 2, 0, 0));

        assertThat(importedSoftware()).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_release r JOIN software s ON s.id = r.software_id"
                                + " WHERE s.added_by = ?",
                        Integer.class,
                        Importer.ID.value()))
                .isEqualTo(2);
    }

    @Test
    void addsToAKnownProgramWhatItLacksOnAnotherRun() {
        servePrograms();
        VektorSection command = new VektorSection("operatsionnye-sistemy");
        http.serve(OS, list("754", MICRODOS));
        run(command);
        jdbc.update("UPDATE software SET description = NULL WHERE added_by = ?", Importer.ID.value());
        jdbc.update("DELETE FROM software_contribution");

        assertThat(run(command)).isEqualTo(new ImportSummary(0, 1, 0, 0));

        assertThat(jdbc.queryForObject(
                        "SELECT description FROM software WHERE added_by = ?", String.class, Importer.ID.value()))
                .isNotBlank();
        assertThat(credits("МикроДОС 3.1 (BIOS 3.11.F.11)")).containsExactly("Филиппов Е.В.:{unknown}");
        assertThat(importedSoftware()).isOne();
    }

    @Test
    void addsWhatIsNewAndKeepsWhatTheSiteDeleted() {
        servePrograms();
        VektorSection command = new VektorSection("operatsionnye-sistemy");
        http.serve(OS, list("754", MICRODOS));
        run(command);

        http.serve(OS, list("753", CPM));

        assertThat(run(command)).isEqualTo(new ImportSummary(1, 0, 0, 0));
        assertThat(importedSoftware()).isEqualTo(2);
    }

    @Test
    void takesAgainAProgramWhoseSoftwareWasDeleted() {
        servePrograms();
        VektorSection command = new VektorSection("operatsionnye-sistemy");
        http.serve(OS, list("753", CPM));
        run(command);
        UUID deleted = jdbc.queryForObject(
                "SELECT entity_id FROM external_origin WHERE kind = 'SOFTWARE' AND external_id = '753'", UUID.class);
        TestActors.store(jdbc);

        deleteSoftware.handle(new DeleteSoftwareCommand(TestActors.ADMIN, new SoftwareId(deleted)));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM external_origin WHERE kind = 'SOFTWARE'", Integer.class))
                .isZero();
        assertThat(run(command)).isEqualTo(new ImportSummary(1, 0, 0, 0));
        assertThat(importedSoftware()).isEqualTo(1);
    }

    @Test
    void createsALabelSharedByProgramsOnce() {
        servePrograms();
        http.serve(
                "https://vektor-06c.ru/programmnoe-obespechenie/operatsionnye-sistemy/cpm-59-copy/",
                page("program-753.html"));
        http.serve(OS, list("753", CPM, "9753", "/programmnoe-obespechenie/operatsionnye-sistemy/cpm-59-copy/"));

        run(new VektorSection("operatsionnye-sistemy"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM label WHERE name = 'Графов А.'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_contribution c JOIN label l ON l.id = c.label_id"
                                + " WHERE l.name = 'Графов А.'",
                        Integer.class))
                .isEqualTo(2);
    }

    @Test
    void reportsWhatEachProgramCameToOnceTheRunIsDone() {
        servePrograms();
        http.fail("https://vektor-06c.ru/upload/iblock/archive-of-cpm.zip");
        http.serve(
                CPM_ARCHIVE_PAGE,
                page("program-753.html")
                        .replaceAll("href=\"(/upload/[^\"]+\\.zip)\"", "href=\"/upload/iblock/archive-of-cpm.zip\""));
        http.serve(OS, list("754", MICRODOS));
        run(new VektorSection("operatsionnye-sistemy"));
        http.serve(OS, list("754", MICRODOS, "753", CPM));

        run(new VektorSection("operatsionnye-sistemy"));

        ImportRunReport report = reports.findLatest(null).orElseThrow();
        assertThat(report.state()).isEqualTo("DONE");
        assertThat(report.endedAt()).isNotNull();
        assertThat(List.of(report.added(), report.known(), report.skipped(), report.failed()))
                .containsExactly(0, 1, 0, 1);
        assertThat(entries(report, ImportRunFailedEntry.class)).singleElement().satisfies(failed -> {
            assertThat(failed.externalId()).isEqualTo("753");
            assertThat(failed.url()).isEqualTo(CPM_ARCHIVE_PAGE);
            assertThat(failed.reason()).isNotBlank();
        });
    }

    @Test
    void reportsTheProgramsAddedWithTheirSoftware() {
        servePrograms();
        http.serve(OS, list("754", MICRODOS));

        run(new VektorSection("operatsionnye-sistemy"));

        assertThat(entries(reports.findLatest(null).orElseThrow(), ImportRunAddedEntry.class))
                .singleElement()
                .satisfies(added -> {
                    assertThat(added.externalId()).isEqualTo("754");
                    assertThat(added.title()).isEqualTo("МикроДОС 3.1 (BIOS 3.11.F.11)");
                    assertThat(added.exists()).isTrue();
                });
    }

    @Test
    void leavesOutTheUtilitiesForThePc() {
        String utility = "/programmnoe-obespechenie/utility-dlya-pc/512-demo/";
        http.serve("https://vektor-06c.ru" + utility, page("program-524.html"));
        http.serve(WHOLE, list("524", utility));

        assertThat(run(null)).isEqualTo(new ImportSummary(0, 0, 1, 0));
        assertThat(importedSoftware()).isZero();
        assertThat(entries(reports.findLatest(null).orElseThrow(), ImportRunSkippedEntry.class))
                .singleElement()
                .satisfies(skipped -> {
                    assertThat(skipped.externalId()).isEqualTo("524");
                    assertThat(skipped.url()).isEqualTo("https://vektor-06c.ru" + utility);
                    assertThat(skipped.reason()).isEqualTo("section");
                    assertThat(skipped.detail()).isEqualTo("utility-dlya-pc");
                    assertThat(skipped.title()).isNotBlank();
                });
    }

    @Test
    void endsAtTheLastProgramOfTheSiteNotCountingThemBeforehand() {
        servePrograms();
        http.serve(OS, list("754", MICRODOS, "753", CPM));

        run(new VektorSection("operatsionnye-sistemy"));

        ImportRunReport report = reports.findLatest(null).orElseThrow();
        assertThat(report.progress().position()).isEqualTo(2);
        assertThat(report.progress().total()).isNull();
        assertThat(report.progress().url()).isEqualTo(CPM_ARCHIVE_PAGE);
    }

    @Test
    void leavesOutAProgramThatFailsWithoutATraceAndGoesOn() {
        servePrograms();
        http.fail("https://vektor-06c.ru/upload/iblock/archive-of-cpm.zip");
        http.serve(
                CPM_ARCHIVE_PAGE,
                page("program-753.html")
                        .replaceAll("href=\"(/upload/[^\"]+\\.zip)\"", "href=\"/upload/iblock/archive-of-cpm.zip\""));
        http.serve(OS, list("753", CPM, "754", MICRODOS));

        assertThat(run(new VektorSection("operatsionnye-sistemy"))).isEqualTo(new ImportSummary(1, 0, 0, 1));

        assertThat(jdbc.queryForList(
                        "SELECT title FROM software WHERE added_by = ?", String.class, Importer.ID.value()))
                .containsExactly("МикроДОС 3.1 (BIOS 3.11.F.11)");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM label WHERE name IN ('Графов А.', 'Синицын А.')", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM external_origin WHERE external_id IN ('753', 'Графов А.')",
                        Integer.class))
                .isZero();
    }

    @Test
    void logsEachPageOfTheListReadAndThenTheFilesAndWhatEachOfItsProgramsCameTo() {
        servePrograms();
        http.serve(OS, paged(list("754", MICRODOS), OS_PAGE_2));
        http.serve("https://vektor-06c.ru" + OS_PAGE_2, list("753", CPM));

        run(new VektorSection("operatsionnye-sistemy"));

        List<ImportRunLogLine> log = reports.findLatest(null).orElseThrow().log();
        assertThat(log)
                .extracting(ImportRunLogLine::kind)
                .containsExactly(
                        "list",
                        "download",
                        "download",
                        "added",
                        "author",
                        "list",
                        "download",
                        "download",
                        "added",
                        "author",
                        "author");
        assertThat(log.get(0).entry()).isEqualTo(new ImportRunListReadEntry(OS, 1, 2, 1));
        assertThat(log.get(1).entry())
                .asInstanceOf(InstanceOfAssertFactories.type(ImportRunDownloadedEntry.class))
                .satisfies(archive -> {
                    assertThat(archive.externalId()).isEqualTo("754");
                    assertThat(archive.title()).isEqualTo("МикроДОС 3.1 (BIOS 3.11.F.11)");
                    assertThat(archive.file()).isEqualTo("archive");
                    assertThat(archive.size()).isPositive();
                });
        assertThat(log.get(2).entry())
                .asInstanceOf(InstanceOfAssertFactories.type(ImportRunDownloadedEntry.class))
                .satisfies(screenshot -> assertThat(screenshot.file()).isEqualTo("screenshot"));
        assertThat(log.get(4).entry())
                .asInstanceOf(InstanceOfAssertFactories.type(ImportRunAuthorEntry.class))
                .satisfies(author -> {
                    assertThat(author.name()).isEqualTo("Филиппов Е.В.");
                    assertThat(author.created()).isTrue();
                });
        assertThat(log.get(5).entry())
                .isEqualTo(new ImportRunListReadEntry("https://vektor-06c.ru" + OS_PAGE_2, 2, 2, 1));
        assertThat(log).extracting(ImportRunLogLine::at).doesNotContainNull().isSorted();
    }

    @Test
    void logsAProgramFoundAgainWithNothingAddedToIt() {
        servePrograms();
        VektorSection section = new VektorSection("operatsionnye-sistemy");
        http.serve(OS, list("754", MICRODOS));
        run(section);

        run(section);

        assertThat(entries(reports.findLatest(null).orElseThrow(), ImportRunKnownEntry.class))
                .singleElement()
                .satisfies(known -> {
                    assertThat(known.externalId()).isEqualTo("754");
                    assertThat(known.supplements()).isEmpty();
                });
    }

    @Test
    void logsTheFailureOfAProgramWithoutWhatItWouldHaveBrought() {
        servePrograms();
        http.fail("https://vektor-06c.ru/upload/iblock/archive-of-cpm.zip");
        http.serve(
                CPM_ARCHIVE_PAGE,
                page("program-753.html")
                        .replaceAll("href=\"(/upload/[^\"]+\\.zip)\"", "href=\"/upload/iblock/archive-of-cpm.zip\""));
        http.serve(OS, list("753", CPM));

        run(new VektorSection("operatsionnye-sistemy"));

        assertThat(reports.findLatest(null).orElseThrow().log())
                .extracting(ImportRunLogLine::kind)
                .containsExactly("list", "failed");
    }

    /** Runs the import as a start does: in a run of its own, whose report it writes. */
    private ImportSummary run(@Nullable VektorSection section) {
        ImportRunId id = new ImportRunId(UUID.randomUUID());
        runs.save(ImportRun.start(id, new ImportScope("vektor-06c.ru", section), nextStart()));
        return handler.handle(new ImportVektorCommand(id, section));
    }

    private Instant nextStart() {
        started = started.plusSeconds(1);
        return started;
    }

    private void servePrograms() {
        http.serve("https://vektor-06c.ru" + JOE_BLADE, page("program-892.html"));
        http.serve("https://vektor-06c.ru" + MICRODOS, page("program-754.html"));
        http.serve("https://vektor-06c.ru" + CPM, page("program-753.html"));
        http.serve("https://vektor-06c.ru" + BOLDBIOS, page("program-763.html"));
    }

    /** The lines of the log of a run telling of one kind, in their order. */
    private static <T extends ImportRunLogEntry> List<T> entries(ImportRunReport report, Class<T> kind) {
        return report.log().stream()
                .map(ImportRunLogLine::entry)
                .filter(kind::isInstance)
                .map(kind::cast)
                .toList();
    }

    /** A list page with the pagination of a section leading to another page of it. */
    private static String paged(String list, String next) {
        return list.replace(
                "</body>",
                "<div class=\"bx-pagination\"><ul><li class=\"bx-active\"><span>1</span></li>" + "<li><a href=\"" + next
                        + "\"><span>2</span></a></li></ul></div></body>");
    }

    private int importedSoftware() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM software WHERE added_by = ?", Integer.class, Importer.ID.value());
        return count == null ? 0 : count;
    }

    private List<String> credits(String title) {
        return jdbc.queryForList(
                "SELECT l.name || ':' || c.role_codes::text FROM software_contribution c"
                        + " JOIN label l ON l.id = c.label_id JOIN software s ON s.id = c.software_id"
                        + " WHERE s.title = ? ORDER BY l.name",
                String.class,
                title);
    }

    private List<String> releaseHardware(String title) {
        return jdbc.queryForList(
                "SELECT h.hardware_code FROM software_release_hardware h"
                        + " JOIN software_release r ON r.id = h.release_id JOIN software s ON s.id = r.software_id"
                        + " WHERE s.title = ?",
                String.class,
                title);
    }
}
