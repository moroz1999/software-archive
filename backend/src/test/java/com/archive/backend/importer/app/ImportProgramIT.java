package com.archive.backend.importer.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.author.app.AttachLabelToAuthorCommand;
import com.archive.backend.author.app.AttachLabelToAuthorHandler;
import com.archive.backend.author.app.CreateAuthorCommand;
import com.archive.backend.author.app.CreateAuthorHandler;
import com.archive.backend.author.app.DeleteAuthorCommand;
import com.archive.backend.author.app.DeleteAuthorHandler;
import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.author.domain.RealName;
import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.geo.domain.CityId;
import com.archive.backend.geo.domain.LocationDraft;
import com.archive.backend.group.app.AttachLabelToGroupCommand;
import com.archive.backend.group.app.AttachLabelToGroupHandler;
import com.archive.backend.group.app.CreateGroupCommand;
import com.archive.backend.group.app.CreateGroupHandler;
import com.archive.backend.group.app.DeleteGroupCommand;
import com.archive.backend.group.app.DeleteGroupHandler;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.group.domain.GroupName;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.importer.domain.ExternalPage;
import com.archive.backend.importer.domain.Importer;
import com.archive.backend.importer.domain.run.ImportRun;
import com.archive.backend.importer.domain.run.ImportRunId;
import com.archive.backend.importer.domain.run.ImportRunRepository;
import com.archive.backend.importer.domain.run.ImportScope;
import com.archive.backend.importer.domain.source.SourceAuthor;
import com.archive.backend.importer.domain.source.SourceAuthorKind;
import com.archive.backend.importer.domain.source.SourceCompoEntry;
import com.archive.backend.importer.domain.source.SourcePlace;
import com.archive.backend.importer.domain.source.SourcePlaceKind;
import com.archive.backend.importer.domain.source.SourceProgram;
import com.archive.backend.importer.domain.source.SourceRelease;
import com.archive.backend.importer.domain.source.SourceWarning;
import com.archive.backend.importer.read.ImportRunAuthorEntry;
import com.archive.backend.importer.read.ImportRunCompoEntry;
import com.archive.backend.importer.read.ImportRunEventEntry;
import com.archive.backend.importer.read.ImportRunKnownEntry;
import com.archive.backend.importer.read.ImportRunLogEntry;
import com.archive.backend.importer.read.ImportRunLogLine;
import com.archive.backend.importer.read.ImportRunPlaceEntry;
import com.archive.backend.importer.read.ImportRunReadRepository;
import com.archive.backend.importer.read.ImportRunReport;
import com.archive.backend.importer.read.ImportRunWarningEntry;
import com.archive.backend.label.app.EditLabelCommand;
import com.archive.backend.label.app.EditLabelHandler;
import com.archive.backend.label.app.MakeAuthorOfLabelCommand;
import com.archive.backend.label.app.MakeAuthorOfLabelHandler;
import com.archive.backend.label.app.MakeGroupOfLabelCommand;
import com.archive.backend.label.app.MakeGroupOfLabelHandler;
import com.archive.backend.label.domain.LabelAttachment;
import com.archive.backend.label.domain.LabelDraft;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.label.domain.LabelName;
import com.archive.backend.label.domain.LabelOwnerChoice;
import com.archive.backend.label.domain.LabelOwnerKind;
import com.archive.backend.label.domain.UnmarkedLabelDraft;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.software.app.CreateReleaseCommand;
import com.archive.backend.software.app.CreateReleaseHandler;
import com.archive.backend.software.app.CreateSoftwareCommand;
import com.archive.backend.software.app.CreateSoftwareHandler;
import com.archive.backend.software.app.DeleteSoftwareCommand;
import com.archive.backend.software.app.DeleteSoftwareHandler;
import com.archive.backend.software.domain.LineageKind;
import com.archive.backend.software.domain.LineageReliability;
import com.archive.backend.software.domain.LineageRework;
import com.archive.backend.software.domain.LineageSource;
import com.archive.backend.software.domain.PreservationStatus;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseContent;
import com.archive.backend.software.domain.ReleaseDate;
import com.archive.backend.software.domain.ReleaseDescription;
import com.archive.backend.software.domain.ReleaseType;
import com.archive.backend.software.domain.ScreenshotFileName;
import com.archive.backend.software.domain.ScreenshotImage;
import com.archive.backend.software.domain.SoftwareDescription;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareLineage;
import com.archive.backend.software.domain.SoftwareLink;
import com.archive.backend.software.domain.SoftwareLinkType;
import com.archive.backend.software.domain.SoftwareTitle;
import com.archive.backend.software.domain.SoftwareUrl;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.session.AccessTokens;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The one import every source goes through (docs/domain/imports.md), against programs as a parser hands them over;
 * every program commits for real.
 */
@IntegrationTest
class ImportProgramIT {

    private static final String ARCHIVE = "test-archive";
    private static final Platform VECTOR = Platform.VECTOR;
    private static final HardwareCode VECTOR_06C = new HardwareCode("vector06c");
    private static final HardwareCode KRISTA_2 = new HardwareCode("krista2");
    private static final HardwareCode TAPE = new HardwareCode("tape");
    private static final CategoryId ARCADE = new CategoryId(UUID.fromString("8536e450-1fc7-5985-9cd2-97b499713a67"));
    private static final UUID KNOWN_CITY = UUID.fromString("00000000-0000-0000-00c1-000000000001");
    private static final byte[] ELITE_ROM = "elite program".getBytes(StandardCharsets.UTF_8);
    private static final byte[] EXTRA_ROM = "extra program".getBytes(StandardCharsets.UTF_8);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};

    @Autowired
    private ImportProgramHandler handler;

    @Autowired
    private CreateSoftwareHandler createSoftware;

    @Autowired
    private CreateReleaseHandler createRelease;

    @Autowired
    private MakeAuthorOfLabelHandler makeAuthor;

    @Autowired
    private DeleteAuthorHandler deleteAuthor;

    @Autowired
    private DeleteSoftwareHandler deleteSoftware;

    @Autowired
    private DeleteGroupHandler deleteGroup;

    @Autowired
    private CreateAuthorHandler createAuthor;

    @Autowired
    private CreateGroupHandler createGroup;

    @Autowired
    private AttachLabelToGroupHandler attachToGroup;

    @Autowired
    private AttachLabelToAuthorHandler attachToAuthor;

    @Autowired
    private EditLabelHandler editLabel;

    @Autowired
    private MakeGroupOfLabelHandler makeGroup;

    @Autowired
    private ImportRunRepository runs;

    @Autowired
    private ImportRunReadRepository reports;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AccessTokens accessTokens;

    /**
     * When the last run of the test started. Each run starts a second after the one before, not by the clock: the
     * latest report is the run started last, and the clock of a busy machine may give two runs one moment or turn back.
     */
    private Instant started = Instant.now();

    @BeforeEach
    void knownCity() {
        TestActors.store(jdbc);
        cleanUp();
        // A city of the archive whose country is not known.
        jdbc.update("INSERT INTO city (id) VALUES (?)", KNOWN_CITY);
        jdbc.update(
                "INSERT INTO city_name (city_id, language, name) VALUES (?, 'en', 'Testgrad'), (?, 'ru', 'Тестоград')",
                KNOWN_CITY,
                KNOWN_CITY);
    }

    @AfterEach
    void cleanUp() {
        // The results, compos and events of the tests, before the software they name.
        jdbc.update(
                "DELETE FROM compo_entry WHERE compo_id IN (SELECT c.id FROM compo c JOIN event e ON e.id = c.event_id"
                        + " WHERE e.name ILIKE '%cafe%' OR e.name ILIKE '%dihalt%')");
        jdbc.update(
                "DELETE FROM compo WHERE event_id IN (SELECT id FROM event WHERE name ILIKE '%cafe%' OR name ILIKE '%dihalt%')");
        jdbc.update("DELETE FROM event WHERE name ILIKE '%cafe%' OR name ILIKE '%dihalt%'");
        jdbc.update("DELETE FROM software WHERE added_by IN (?, ?)", Importer.ID.value(), TestActors.ADMIN_ID.value());
        // What the import added, and what the archive had before it: people and groups an administrator added.
        for (UUID adder : List.of(Importer.ID.value(), TestActors.ADMIN_ID.value())) {
            jdbc.update("DELETE FROM label WHERE added_by = ?", adder);
            jdbc.update(
                    "DELETE FROM entity_location WHERE entity_id IN (SELECT id FROM person WHERE added_by = ?)"
                            + " OR entity_id IN (SELECT id FROM \"group\" WHERE added_by = ?)",
                    adder,
                    adder);
            jdbc.update("DELETE FROM person WHERE added_by = ?", adder);
            jdbc.update("DELETE FROM \"group\" WHERE added_by = ?", adder);
        }
        jdbc.update("DELETE FROM external_origin");
        jdbc.update("DELETE FROM city WHERE country_id IS NULL");
        jdbc.update("DELETE FROM country WHERE id IN (SELECT country_id FROM country_name WHERE name = 'Атлантида')");
        jdbc.update("DELETE FROM import_run");
    }

    @Test
    void addsEveryReleaseOfAProgramWithItsFileDescriptionAndDate() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .releases(
                        new SourceRelease(
                                null,
                                ReleaseDate.ofYear(Year.of(1990)),
                                Set.of(),
                                upload("digger.zip", zip(Map.of("DIGGER.ROM", ELITE_ROM)))),
                        new SourceRelease(
                                new ReleaseDescription("Исправленная версия"),
                                ReleaseDate.ofDay(LocalDate.of(1991, 3, 7)),
                                Set.of(TAPE),
                                upload("digger-fixed.zip", zip(Map.of("DIGGER2.ROM", EXTRA_ROM)))),
                        new SourceRelease(new ReleaseDescription("Кассетная версия"), null, Set.of(), null))
                .build());

        assertThat(jdbc.queryForList(
                        "SELECT coalesce(archive_file_name, '-') || ' | ' || coalesce(description, '-') || ' | '"
                                + " || coalesce(release_year::text, '-') || ' | ' || coalesce(release_day::text, '-')"
                                + " FROM software_release WHERE software_id = ?",
                        String.class,
                        software("Digger")))
                .containsExactlyInAnyOrder(
                        "digger.zip | - | 1990 | -",
                        "digger-fixed.zip | Исправленная версия | 1991 | 1991-03-07",
                        "- | Кассетная версия | - | -");
    }

    @Test
    void takesAProgramOneOfWhoseFilesIsAReleaseOfTheArchiveAsTheSameSoftware() {
        SoftwareId ours = ourSoftware("Digger", zip(Map.of("DIGGER2.ROM", EXTRA_ROM)));

        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .releases(
                        new SourceRelease(
                                null, null, Set.of(), upload("digger.zip", zip(Map.of("DIGGER.ROM", ELITE_ROM)))),
                        new SourceRelease(
                                null,
                                null,
                                Set.of(),
                                upload("digger-fixed.zip", zip(Map.of("DIGGER2.ROM", EXTRA_ROM)))))
                .build());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM software WHERE title = 'Digger'", Integer.class))
                .isOne();
        assertThat(origin("SOFTWARE", "1")).isEqualTo(ours.value());
        assertThat(lastReport().known()).isOne();
    }

    @Test
    void creditsEveryAuthorWithTheRolesTheSourceTells() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .authors(
                        SourceAuthor.label(new LabelName("Савин В."), List.of("unknown")),
                        SourceAuthor.label(new LabelName("АКТ"), List.of("publisher")),
                        SourceAuthor.label(new LabelName("Manwe/SandS"), List.of("graphics", "music")))
                .build());

        assertThat(jdbc.queryForList(
                        "SELECT l.name || ': ' || array_to_string(c.role_codes, ' ') FROM software_contribution c"
                                + " JOIN label l ON l.id = c.label_id WHERE c.software_id = ?",
                        String.class,
                        software("Digger")))
                .containsExactlyInAnyOrder("Савин В.: unknown", "АКТ: publisher", "Manwe/SandS: graphics music");
    }

    @Test
    void addsTheLinksOfANewProgramEachAddressOnce() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .links(
                        link(SoftwareLinkType.GENERAL, "https://www.pouet.net/prod.php?which=1"),
                        link(SoftwareLinkType.HOMEPAGE, "https://github.com/someone/digger"),
                        link(SoftwareLinkType.YOUTUBE, "https://youtu.be/xyz"),
                        link(SoftwareLinkType.GENERAL, "https://www.pouet.net/prod.php?which=1"))
                .build());

        assertThat(links(software("Digger")))
                .containsExactlyInAnyOrder(
                        "general https://www.pouet.net/prod.php?which=1",
                        "homepage https://github.com/someone/digger",
                        "youtube https://youtu.be/xyz");
    }

    @Test
    void addsToAKnownProgramOnlyTheLinksItLacks() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .links(link(SoftwareLinkType.GENERAL, "https://www.pouet.net/prod.php?which=1"))
                .build());

        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .links(
                        link(SoftwareLinkType.GENERAL, "https://www.pouet.net/prod.php?which=1"),
                        link(SoftwareLinkType.YOUTUBE, "https://youtu.be/xyz"))
                .build());

        assertThat(links(software("Digger")))
                .containsExactlyInAnyOrder(
                        "general https://www.pouet.net/prod.php?which=1", "youtube https://youtu.be/xyz");
    }

    @Test
    void tellsWhereANewProgramComesFrom() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .lineage(PORT_OF_DIGGER)
                .build());

        assertThat(lineage(software("Digger"))).isEqualTo("port reliable {original-material-used} Digger, IBM PC");
    }

    @Test
    void fillsTheLineageOfAKnownProgramOnlyWhileItIsUnknown() {
        importProgram(
                program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM))).build());

        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .lineage(PORT_OF_DIGGER)
                .build());
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .lineage(new SoftwareLineage(LineageKind.REMAKE, null, Set.of(), null))
                .build());

        assertThat(lineage(software("Digger"))).isEqualTo("port reliable {original-material-used} Digger, IBM PC");
        assertThat(entries(reports.findLatest(null).orElseThrow(), ImportRunKnownEntry.class))
                .singleElement()
                .satisfies(known -> assertThat(known.supplements()).isEmpty());
    }

    @Test
    void reportsTheLineageAddedToAKnownProgram() {
        importProgram(
                program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM))).build());

        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .lineage(PORT_OF_DIGGER)
                .build());

        assertThat(entries(lastReport(), ImportRunKnownEntry.class))
                .singleElement()
                .satisfies(known -> assertThat(known.supplements()).containsExactly("lineage"));
    }

    @Test
    void logsTheWarningsOfAProgramAfterWhatItCameToAndCountsThem() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .warnings(
                        new SourceWarning(SourceWarning.Kind.GENRE, "Симулятор"),
                        new SourceWarning(SourceWarning.Kind.FILE_MISSING, "lost.zip"))
                .build());

        ImportRunReport report = lastReport();
        assertThat(report.warnings()).isEqualTo(2);
        assertThat(report.log()).extracting(ImportRunLogLine::kind).containsExactly("added", "warning", "warning");
        assertThat(entries(report, ImportRunWarningEntry.class))
                .containsExactly(
                        new ImportRunWarningEntry(
                                "1", "https://test-archive.invalid/1", "Digger", "genre", "Симулятор"),
                        new ImportRunWarningEntry(
                                "1", "https://test-archive.invalid/1", "Digger", "file-missing", "lost.zip"));
    }

    @Test
    void countsTheWarningsOfTheWholeRunWhenOnlyTheLinesAfterOneAreAsked() {
        importProgram(program("1", "Digger", zip(Map.of("DIGGER.ROM", ELITE_ROM)))
                .warnings(new SourceWarning(SourceWarning.Kind.GENRE, "Симулятор"))
                .build());
        long last = lastReport().log().getLast().seq();

        assertThat(reports.findLatest(last).orElseThrow().warnings()).isOne();
    }

    @Test
    void entersANewProgramInANewCompoOfANewPartyAndReportsTheEventAndTheCompoItCreated() {
        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", 2))
                .build());

        assertThat(jdbc.queryForMap(
                        "SELECT type, format, year, date_start, date_end FROM event WHERE name = 'CAFe 2019'"))
                .containsEntry("type", "demoparty")
                .containsEntry("format", null)
                .containsEntry("year", 2019)
                .containsEntry("date_start", null)
                .containsEntry("date_end", null);
        assertThat(results(software("Lion"))).containsExactly("CAFe 2019 / BK intro (no type) / 2");
        UUID event = event("CAFe 2019");
        UUID compo = compo(event, "BK intro");
        ImportRunReport report = lastReport();
        assertThat(report.log()).extracting(ImportRunLogLine::kind).containsExactly("added", "event", "compo");
        assertThat(entries(report, ImportRunEventEntry.class))
                .containsExactly(new ImportRunEventEntry(event, "CAFe 2019", true));
        assertThat(entries(report, ImportRunCompoEntry.class))
                .containsExactly(new ImportRunCompoEntry(event, compo, "BK intro", "CAFe 2019", true));
    }

    @Test
    void findsThePartyAndTheCompoOfTheArchiveByTheirLettersAndDigitsWhateverTheCase() {
        UUID event = insertEvent("cafe'2019");
        insertCompo(event, "bk-intro");

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK Intro", 2))
                .build());

        assertThat(results(software("Lion"))).containsExactly("cafe'2019 / bk-intro (no type) / 2");
        assertThat(lastReport().log()).extracting(ImportRunLogLine::kind).containsExactly("added");
    }

    @Test
    void createsInThePartyFoundTheCompoItLacks() {
        UUID event = insertEvent("CAFe 2019");
        insertCompo(event, "Wild");

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", null))
                .build());

        assertThat(jdbc.queryForList("SELECT name FROM compo WHERE event_id = ? ORDER BY name", String.class, event))
                .containsExactly("BK intro", "Wild");
        assertThat(results(software("Lion"))).containsExactly("CAFe 2019 / BK intro (no type) / -");
        assertThat(lastReport().log()).extracting(ImportRunLogLine::kind).containsExactly("added", "compo");
    }

    @Test
    void takesNoResultWhenTheArchiveHasTwoPartiesOfItsTitleAndWarnsOfIt() {
        insertEvent("CAFe 2019");
        insertEvent("CAFE-2019");

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", 2))
                .build());

        assertThat(results(software("Lion"))).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event WHERE name ILIKE '%cafe%'", Integer.class))
                .isEqualTo(2);
        ImportRunReport report = lastReport();
        assertThat(report.warnings()).isOne();
        assertThat(entries(report, ImportRunWarningEntry.class))
                .containsExactly(new ImportRunWarningEntry(
                        "1", "https://test-archive.invalid/1", "Lion", "event-ambiguous", "CAFe 2019"));
    }

    @Test
    void takesNoResultWhenThePartyHasTwoComposOfItsTitleAndWarnsOfIt() {
        UUID event = insertEvent("CAFe 2019");
        insertCompo(event, "BK intro");
        insertCompo(event, "BK-Intro");

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", 2))
                .build());

        assertThat(results(software("Lion"))).isEmpty();
        assertThat(entries(lastReport(), ImportRunWarningEntry.class))
                .containsExactly(new ImportRunWarningEntry(
                        "1", "https://test-archive.invalid/1", "Lion", "compo-ambiguous", "BK intro"));
    }

    @Test
    void takesNoResultOfSoftwareThatHasResultsAlready() {
        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", 2))
                .build());

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("DiHALT Summer 2021", 2021, "oldskool demo", 1))
                .build());

        assertThat(results(software("Lion"))).containsExactly("CAFe 2019 / BK intro (no type) / 2");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event WHERE name ILIKE '%dihalt%'", Integer.class))
                .isZero();
        assertThat(lastReport().log()).extracting(ImportRunLogLine::kind).containsExactly("known");
    }

    @Test
    void entersAKnownProgramWithoutResultsInTheCompoTheSourceNames() {
        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM))).build());

        importProgram(program("1", "Lion", zip(Map.of("LION.ROM", ELITE_ROM)))
                .compoEntries(result("CAFe 2019", 2019, "BK intro", 1))
                .build());

        assertThat(results(software("Lion"))).containsExactly("CAFe 2019 / BK intro (no type) / 1");
    }

    private static SourceCompoEntry result(String event, int year, String compo, @Nullable Integer place) {
        return new SourceCompoEntry(
                new EventTitle(event),
                Year.of(year),
                new CompoTitle(compo),
                place == null ? null : new Placement(place));
    }

    /** The results of the software, one line each: the event, the compo with its type, the place. */
    private List<String> results(UUID software) {
        return jdbc.queryForList(
                "SELECT e.name || ' / ' || c.name || ' (' || coalesce(c.category, 'no type') || ') / '"
                        + " || coalesce(ce.placement::text, '-')"
                        + " FROM compo_entry ce JOIN compo c ON c.id = ce.compo_id JOIN event e ON e.id = c.event_id"
                        + " WHERE ce.software_id = ? ORDER BY 1",
                String.class,
                software);
    }

    private UUID insertEvent(String title) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO event (id, name, type) VALUES (?, ?, 'demoparty')", id, title);
        return id;
    }

    private void insertCompo(UUID event, String title) {
        jdbc.update("INSERT INTO compo (id, event_id, name) VALUES (?, ?, ?)", UUID.randomUUID(), event, title);
    }

    private UUID event(String title) {
        return jdbc.queryForObject("SELECT id FROM event WHERE name = ?", UUID.class, title);
    }

    private UUID compo(UUID event, String title) {
        return jdbc.queryForObject("SELECT id FROM compo WHERE event_id = ? AND name = ?", UUID.class, event, title);
    }

    private static final SoftwareLineage PORT_OF_DIGGER = new SoftwareLineage(
            LineageKind.PORT,
            LineageReliability.RELIABLE,
            Set.of(LineageRework.ORIGINAL_MATERIAL_USED),
            new LineageSource("Digger, IBM PC"));

    private static SoftwareLink link(SoftwareLinkType type, String url) {
        return new SoftwareLink(type, new SoftwareUrl(url));
    }

    private List<String> links(UUID software) {
        return jdbc.queryForList(
                "SELECT type || ' ' || url FROM software_links WHERE software_id = ?", String.class, software);
    }

    /** The lineage of software as one line: its kind, reliability, rework and original. */
    private String lineage(UUID software) {
        return jdbc.queryForObject(
                "SELECT concat_ws(' ', lineage_kind, lineage_reliability, lineage_rework::text, lineage_source)"
                        + " FROM software WHERE id = ?",
                String.class,
                software);
    }

    @Test
    void writesWhatItAddsToTheJournalAsTheImporter() throws Exception {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .screenshots(screenshot("elite.png", 100))
                .links(link(SoftwareLinkType.YOUTUBE, "https://youtu.be/xyz"))
                .build());

        UUID software = software("Elite");
        mvc.perform(get("/api/journal")
                        .param("user", "importer")
                        .param("size", "100")
                        .with(TestActors.bearer(accessTokens, TestActors.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].user").value(everyItem(equalTo("importer"))))
                .andExpect(jsonPath("$.content[*].action")
                        .value(hasItems(
                                "software.create",
                                "release.create",
                                "label.create",
                                "pictures.add",
                                "software.add-links")))
                .andExpect(jsonPath("$.content[?(@.action == 'software.create')].subject.id")
                        .value(hasItem(software.toString())))
                .andExpect(jsonPath("$.content[?(@.action == 'pictures.add')].parameters.images[0].name")
                        .value(hasItem("elite.png")))
                .andExpect(jsonPath("$.content[?(@.action == 'pictures.add')].parameters.images[0].size")
                        .value(hasItem(100)));
    }

    @Test
    void addsANewProgramWithItsReleaseScreenshotsAuthorsAndOrigin() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .description("Theirs")
                .hardware(KRISTA_2)
                .releaseHardware(TAPE)
                .categories(ARCADE)
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .screenshots(screenshot("elite.png", 100))
                .build());

        UUID software = software("Elite");
        assertThat(jdbc.queryForObject("SELECT description FROM software WHERE id = ?", String.class, software))
                .isEqualTo("Theirs");
        assertThat(jdbc.queryForList(
                        "SELECT hardware_code FROM software_hardware WHERE software_id = ?", String.class, software))
                .containsExactly("krista2");
        assertThat(jdbc.queryForList(
                        "SELECT h.hardware_code FROM software_release_hardware h"
                                + " JOIN software_release r ON r.id = h.release_id WHERE r.software_id = ?",
                        String.class,
                        software))
                .containsExactly("tape");
        assertThat(jdbc.queryForList(
                        "SELECT category_id FROM software_category WHERE software_id = ?", UUID.class, software))
                .containsExactly(ARCADE.value());
        assertThat(screenshots(software)).containsExactly("elite.png:100");
        assertThat(labelCredits(software)).containsExactly("IVAN A");
        assertThat(origin("SOFTWARE", "1")).isEqualTo(software);
        assertThat(lastReport().added()).isOne();
    }

    @Test
    void takesAProgramWhoseProgramFilesTheArchiveHasAsTheSameSoftwareAndAddsWhatItLacks() {
        SoftwareId ours = ourSoftware("Elite", zip(Map.of("ELITE.ROM", ELITE_ROM, "readme.txt", bytes("Read me"))));

        importProgram(program("1", "Elite (other title)", zip(Map.of("games/elite.rom", ELITE_ROM)))
                .description("Theirs")
                .categories(ARCADE)
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .build());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM software WHERE title LIKE 'Elite%'", Integer.class))
                .isOne();
        assertThat(jdbc.queryForMap("SELECT title, description FROM software WHERE id = ?", ours.value()))
                .containsEntry("title", "Elite")
                .containsEntry("description", "Theirs");
        assertThat(jdbc.queryForList(
                        "SELECT category_id FROM software_category WHERE software_id = ?", UUID.class, ours.value()))
                .containsExactly(ARCADE.value());
        assertThat(labelCredits(ours.value())).containsExactly("IVAN A");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_release WHERE software_id = ?", Integer.class, ours.value()))
                .isOne();
        assertThat(origin("SOFTWARE", "1")).isEqualTo(ours.value());
        ImportRunReport report = lastReport();
        assertThat(List.of(report.added(), report.known())).containsExactly(0, 1);
        assertThat(entries(report, ImportRunKnownEntry.class)).singleElement().satisfies(known -> {
            assertThat(known.externalId()).isEqualTo("1");
            assertThat(known.softwareId()).isEqualTo(ours.value());
            assertThat(known.title()).isEqualTo("Elite (other title)");
            assertThat(known.exists()).isTrue();
            assertThat(known.supplements())
                    .containsExactlyInAnyOrder("description", "release-date", "categories", "credits");
        });
    }

    @Test
    void reportsAKnownProgramThatLackedNothingAsSuch() {
        SourceProgram elite = program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .description("Theirs")
                .screenshots(screenshot("elite.png", 100))
                .build();
        importProgram(elite);

        importProgram(elite);

        assertThat(entries(lastReport(), ImportRunKnownEntry.class))
                .singleElement()
                .satisfies(known -> assertThat(known.supplements()).isEmpty());
    }

    @Test
    void reportsTheScreenshotsAddedToAKnownProgram() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM))).build());

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .screenshots(screenshot("elite.png", 100))
                .build());

        assertThat(entries(lastReport(), ImportRunKnownEntry.class))
                .singleElement()
                .satisfies(known -> assertThat(known.supplements()).containsExactly("screenshots"));
    }

    @Test
    void reportsTheAuthorsAndPlacesItCreatedForAProgram() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(
                        SourceAuthor.label(new LabelName("IVAN A")),
                        person(
                                "17",
                                "IVAN",
                                "Иван Андреев",
                                new SourcePlace("Новоград", Language.RU, SourcePlaceKind.CITY)),
                        new SourceAuthor(
                                "18",
                                new LabelName("Fenomen"),
                                SourceAuthorKind.GROUP,
                                null,
                                new SourcePlace("Атлантида", Language.RU, SourcePlaceKind.COUNTRY)))
                .build());

        ImportRunReport report = lastReport();
        assertThat(entries(report, ImportRunAuthorEntry.class))
                .extracting(
                        author -> author.kind() + ":" + author.name() + ":" + author.created() + ":" + author.exists())
                .containsExactly("label:IVAN A:true:true", "author:IVAN:true:true", "group:Fenomen:true:true");
        assertThat(entries(report, ImportRunAuthorEntry.class))
                .extracting(ImportRunAuthorEntry::id)
                .containsExactly(
                        jdbc.queryForObject("SELECT id FROM label WHERE name = 'IVAN A'", UUID.class),
                        origin("AUTHOR", "17"),
                        origin("GROUP", "18"));
        assertThat(entries(report, ImportRunPlaceEntry.class))
                .extracting(place -> place.kind() + ":" + place.name())
                .containsExactly("city:Новоград", "country:Атлантида");
    }

    @Test
    void reportsTheAuthorsFoundInTheArchiveOnlyTheFirstTime() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", KNOWN_CITY);
        SourceAuthor ivan =
                person("17", "IVAN", "Иван Андреев", new SourcePlace("Testgrad", Language.EN, SourcePlaceKind.CITY));

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(ivan)
                .build());

        ImportRunReport first = lastReport();
        assertThat(entries(first, ImportRunAuthorEntry.class)).singleElement().satisfies(author -> {
            assertThat(author.kind()).isEqualTo("author");
            assertThat(author.id()).isEqualTo(ours);
            assertThat(author.name()).isEqualTo("IVAN");
            assertThat(author.created()).isFalse();
        });
        assertThat(entries(first, ImportRunPlaceEntry.class)).isEmpty();

        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(ivan)
                .build());

        assertThat(entries(lastReport(), ImportRunAuthorEntry.class)).isEmpty();
    }

    @Test
    void takesThePreservationStatusOfTheSourceForANewProgramAndForAKnownOneWhileItIsUnknown() {
        SoftwareId unknown = ourSoftware("Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)));
        SoftwareId inSales = ourSoftware("Zork", zip(Map.of("ZORK.ROM", bytes("Zork"))));
        jdbc.update("UPDATE software SET preservation = 'in-sales' WHERE id = ?", inSales.value());

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .preservation(PreservationStatus.MISSING_IN_ACTION)
                .build());
        importProgram(program("2", "Zork", zip(Map.of("ZORK.ROM", bytes("Zork"))))
                .preservation(PreservationStatus.MISSING_IN_ACTION)
                .build());
        importProgram(program("3", "Nature", zip(Map.of("NATURE.ROM", bytes("Nature"))))
                .preservation(PreservationStatus.MISSING_IN_ACTION)
                .build());

        assertThat(preservation(unknown.value())).isEqualTo("missing-in-action");
        assertThat(preservation(inSales.value())).isEqualTo("in-sales");
        assertThat(preservation(software("Nature"))).isEqualTo("missing-in-action");
    }

    @Test
    void addsAsAnotherProgramOneWithAProgramFileMoreThanTheArchiveHas() {
        SoftwareId ours = ourSoftware("Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)));

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM, "EXTRA.ROM", EXTRA_ROM)))
                .build());

        assertThat(jdbc.queryForList("SELECT id FROM software WHERE title = 'Elite'", UUID.class))
                .hasSize(2)
                .contains(ours.value());
        assertThat(lastReport().added()).isOne();
    }

    @Test
    void keepsTwoEntriesOfOneSourceWithTheSameFilesTwoPrograms() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM))).build());
        importProgram(program("2", "Elite (copy)", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .build());

        assertThat(origin("SOFTWARE", "1")).isNotEqualTo(origin("SOFTWARE", "2"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM software WHERE title LIKE 'Elite%'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void forgetsWhereADeletedPersonOrGroupCameFromAndTakesThemAgainAsNew() {
        SourceAuthor person = new SourceAuthor(
                "17",
                new LabelName("IVAN"),
                SourceAuthorKind.PERSON,
                new RealName("Иван Андреев"),
                new SourcePlace("Testgrad", Language.EN, SourcePlaceKind.CITY));
        SourceAuthor group = new SourceAuthor("18", new LabelName("Fenomen"), SourceAuthorKind.GROUP, null, null);
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person, group)
                .build());
        UUID deletedPerson = origin("AUTHOR", "17");
        UUID deletedGroup = origin("GROUP", "18");

        deleteAuthor.handle(new DeleteAuthorCommand(TestActors.ADMIN, new AuthorId(deletedPerson)));
        deleteGroup.handle(new DeleteGroupCommand(TestActors.ADMIN, new GroupId(deletedGroup)));

        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM external_origin WHERE entity_id IN (?, ?)",
                        Integer.class,
                        deletedPerson,
                        deletedGroup))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM entity_location WHERE entity_id = ?", Integer.class, deletedPerson))
                .isZero();
        assertThat(software("Elite")).isNotNull();
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_release WHERE software_id = ?",
                        Integer.class,
                        software("Elite")))
                .isOne();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM city WHERE id = ?", Integer.class, KNOWN_CITY))
                .isOne();
        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(person, group)
                .build());
        assertThat(origin("AUTHOR", "17")).isNotEqualTo(deletedPerson);
        assertThat(origin("GROUP", "18")).isNotEqualTo(deletedGroup);
    }

    @Test
    void deletingSoftwareForgetsOnlyTheSoftwareAndKeepsItsAuthors() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(
                        SourceAuthor.label(new LabelName("IVAN A")),
                        new SourceAuthor("18", new LabelName("Fenomen"), SourceAuthorKind.GROUP, null, null))
                .build());
        UUID software = software("Elite");

        deleteSoftware.handle(new DeleteSoftwareCommand(TestActors.ADMIN, new SoftwareId(software)));

        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM release_file f JOIN software_release r ON r.id = f.release_id"
                                + " WHERE r.software_id = ?",
                        Integer.class,
                        software))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM external_origin WHERE kind = 'SOFTWARE'", Integer.class))
                .isZero();
        assertThat(jdbc.queryForList("SELECT kind FROM external_origin ORDER BY kind", String.class))
                .containsExactly("GROUP", "LABEL");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM label WHERE name = 'IVAN A'", Integer.class))
                .isOne();
    }

    @Test
    void addsAsAnotherProgramOneWithoutProgramFiles() {
        ourSoftware("Elite", zip(Map.of("readme.txt", bytes("Read me"))));

        importProgram(program("1", "Elite", zip(Map.of("readme.txt", bytes("Read me"))))
                .build());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM software WHERE title = 'Elite'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void addsOnAnotherRunWhatTheSourceGotSinceAndKeepsWhatTheArchiveHas() {
        byte[] file = zip(Map.of("ELITE.ROM", ELITE_ROM));
        importProgram(program("1", "Elite", file)
                .description("Theirs")
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .screenshots(screenshot("one.png", 100))
                .build());
        UUID software = software("Elite");
        jdbc.update("UPDATE software SET description = 'Ours' WHERE id = ?", software);

        importProgram(program("1", "Elite", file)
                .description("Theirs, changed")
                .authors(SourceAuthor.label(new LabelName("IVAN A")), SourceAuthor.label(new LabelName("ZORK")))
                .screenshots(screenshot("one-again.png", 100), screenshot("two.png", 200))
                .build());

        assertThat(jdbc.queryForObject("SELECT description FROM software WHERE id = ?", String.class, software))
                .isEqualTo("Ours");
        assertThat(labelCredits(software)).containsExactly("IVAN A", "ZORK");
        assertThat(screenshots(software)).containsExactlyInAnyOrder("one.png:100", "two.png:200");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_release WHERE software_id = ?", Integer.class, software))
                .isOne();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM label WHERE name = 'IVAN A'", Integer.class))
                .isOne();
    }

    @Test
    void creditsThePersonAnImportedLabelWasMadeInto() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .build());
        UUID label = jdbc.queryForObject("SELECT id FROM label WHERE name = 'IVAN A'", UUID.class);
        UUID person = makeAuthor
                .handle(new MakeAuthorOfLabelCommand(TestActors.ADMIN, new LabelId(label)))
                .value();

        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(SourceAuthor.label(new LabelName("IVAN A")))
                .build());

        assertThat(jdbc.queryForObject(
                        "SELECT person_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Exolon")))
                .isEqualTo(person);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM label WHERE name = 'IVAN A'", Integer.class))
                .isZero();
    }

    @Test
    void creditsAnImportedLabelAttachedToAGroupSinceUnderThatLabel() {
        UUID label = importedLabel();
        UUID group = ourGroup("CodeMasters", List.of(), null);
        attachToGroup.handle(new AttachLabelToGroupCommand(TestActors.ADMIN, new LabelId(label), new GroupId(group)));

        importAnotherProgramOfTheLabel();

        assertThat(creditOfExolon()).containsEntry("label_id", label);
    }

    @Test
    void creditsAnImportedLabelAttachedToAPersonSinceUnderThatLabel() {
        UUID label = importedLabel();
        UUID person = ourPerson("Иван Андреев", "IVAN", null);
        attachToAuthor.handle(new AttachLabelToAuthorCommand(
                TestActors.ADMIN, new LabelAttachment(new LabelId(label), false), new AuthorId(person)));

        importAnotherProgramOfTheLabel();

        assertThat(creditOfExolon()).containsEntry("label_id", label);
    }

    @Test
    void creditsAnImportedLabelMovedFromAGroupToAPersonUnderThatLabel() {
        UUID label = importedLabel();
        UUID group = ourGroup("CodeMasters", List.of(), null);
        attachToGroup.handle(new AttachLabelToGroupCommand(TestActors.ADMIN, new LabelId(label), new GroupId(group)));
        UUID person = ourPerson("Иван Андреев", "IVAN", null);
        editLabel.handle(new EditLabelCommand(
                TestActors.ADMIN,
                new LabelId(label),
                new LabelName("Code Masters"),
                new LabelOwnerChoice(LabelOwnerKind.AUTHOR, person, false),
                List.of()));

        importAnotherProgramOfTheLabel();

        assertThat(creditOfExolon()).containsEntry("label_id", label);
    }

    @Test
    void creditsAnImportedLabelTakenAwayFromItsGroupUnderThatLabel() {
        UUID label = importedLabel();
        UUID group = ourGroup("CodeMasters", List.of(), null);
        attachToGroup.handle(new AttachLabelToGroupCommand(TestActors.ADMIN, new LabelId(label), new GroupId(group)));
        editLabel.handle(new EditLabelCommand(
                TestActors.ADMIN, new LabelId(label), new LabelName("Code Masters"), null, List.of()));

        importAnotherProgramOfTheLabel();

        assertThat(creditOfExolon()).containsEntry("label_id", label);
    }

    @Test
    void creditsTheGroupAnImportedLabelWasMadeInto() {
        UUID label = importedLabel();
        UUID group = makeGroup
                .handle(new MakeGroupOfLabelCommand(TestActors.ADMIN, new LabelId(label), Set.of()))
                .value();

        importAnotherProgramOfTheLabel();

        assertThat(creditOfExolon()).containsEntry("group_id", group);
    }

    @Test
    void findsNothingToAddToAProgramWhoseImportedLabelWasAttachedToAGroupSince() {
        UUID label = importedLabel();
        UUID group = ourGroup("CodeMasters", List.of(), null);
        attachToGroup.handle(new AttachLabelToGroupCommand(TestActors.ADMIN, new LabelId(label), new GroupId(group)));

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("Code Masters")))
                .build());

        assertThat(jdbc.queryForList(
                        "SELECT label_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .containsExactly(label);
    }

    /** The label of nobody the import made of the author of its first program. */
    private UUID importedLabel() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("Code Masters")))
                .build());
        return jdbc.queryForObject("SELECT id FROM label WHERE name = 'Code Masters'", UUID.class);
    }

    private void importAnotherProgramOfTheLabel() {
        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(SourceAuthor.label(new LabelName("Code Masters")))
                .build());
    }

    private Map<String, Object> creditOfExolon() {
        return jdbc.queryForMap(
                "SELECT person_id, group_id, label_id FROM software_contribution WHERE software_id = ?",
                software("Exolon"));
    }

    @Test
    void makesAPersonOfAnAuthorWithARealNameFromACityFoundByItsNameInAnyLanguage() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor(
                        "17",
                        new LabelName("IVAN"),
                        SourceAuthorKind.PERSON,
                        new RealName("Иван Андреев"),
                        new SourcePlace("Testgrad", Language.RU, SourcePlaceKind.CITY)))
                .build());

        UUID person = origin("AUTHOR", "17");
        assertThat(jdbc.queryForObject("SELECT real_name FROM person WHERE id = ?", String.class, person))
                .isEqualTo("Иван Андреев");
        assertThat(jdbc.queryForObject("SELECT person_id FROM label WHERE name = 'IVAN'", UUID.class))
                .isEqualTo(person);
        assertThat(cityOf(person)).isEqualTo(KNOWN_CITY);
    }

    @Test
    void creditsAPersonUnderTheNicknameTheProgramCameOutUnderEachTime() {
        SourceAuthor ivan = new SourceAuthor(
                "17", new LabelName("IVAN"), SourceAuthorKind.PERSON, new RealName("Иван Андреев"), null);
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(ivan)
                .build());
        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(ivan)
                .build());

        UUID nickname = jdbc.queryForObject("SELECT id FROM label WHERE name = 'IVAN'", UUID.class);
        for (String title : List.of("Elite", "Exolon")) {
            assertThat(jdbc.queryForMap(
                            "SELECT person_id, label_id FROM software_contribution WHERE software_id = ?",
                            software(title)))
                    .containsEntry("person_id", null)
                    .containsEntry("label_id", nickname);
        }
    }

    @Test
    void creditsThePersonItselfOnceTheNicknameIsNoLongerTheirs() {
        SourceAuthor ivan = new SourceAuthor(
                "17", new LabelName("IVAN"), SourceAuthorKind.PERSON, new RealName("Иван Андреев"), null);
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(ivan)
                .build());
        UUID person = origin("AUTHOR", "17");
        jdbc.update("UPDATE label SET name = 'IVAN THE GREAT' WHERE person_id = ?", person);

        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(ivan)
                .build());

        assertThat(jdbc.queryForObject(
                        "SELECT person_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Exolon")))
                .isEqualTo(person);
    }

    @Test
    void createsACityTheArchiveDoesNotHaveOfNoKnownCountryNamedInTheLanguageOfTheSource() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor(
                        "17",
                        new LabelName("IVAN"),
                        SourceAuthorKind.PERSON,
                        new RealName("Иван Андреев"),
                        new SourcePlace("Новоград", Language.RU, SourcePlaceKind.CITY)))
                .build());

        UUID city = cityOf(origin("AUTHOR", "17"));
        assertThat(jdbc.queryForObject("SELECT country_id FROM city WHERE id = ?", UUID.class, city))
                .isNull();
        assertThat(jdbc.queryForObject(
                        "SELECT country_id FROM entity_location WHERE entity_type = 'PERSON' AND entity_id = ?",
                        UUID.class,
                        origin("AUTHOR", "17")))
                .isNull();
        assertThat(jdbc.queryForList(
                        "SELECT language || ':' || name FROM city_name WHERE city_id = ?", String.class, city))
                .containsExactly("ru:Новоград");
    }

    @Test
    void makesAGroupWithoutTypesOfAnAuthorTheSourceTellsIsAGroup() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor("18", new LabelName("Fenomen"), SourceAuthorKind.GROUP, null, null))
                .build());

        UUID group = origin("GROUP", "18");
        assertThat(jdbc.queryForObject("SELECT name FROM \"group\" WHERE id = ?", String.class, group))
                .isEqualTo("Fenomen");
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM group_group_type WHERE group_id = ?", Integer.class, group))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT group_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .isEqualTo(group);
    }

    @Test
    void fillsOnlyTheEmptyFieldsOfAnAuthorItKnows() {
        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor("17", new LabelName("IVAN"), SourceAuthorKind.PERSON, null, null))
                .build());
        importProgram(program("2", "Exolon", zip(Map.of("EXOLON.ROM", EXTRA_ROM)))
                .authors(new SourceAuthor(
                        "17",
                        new LabelName("IVAN"),
                        SourceAuthorKind.PERSON,
                        new RealName("Иван Андреев"),
                        new SourcePlace("Testgrad", Language.EN, SourcePlaceKind.CITY)))
                .build());
        importProgram(program("3", "Xevious", zip(Map.of("XEVIOUS.ROM", bytes("xevious"))))
                .authors(new SourceAuthor(
                        "17",
                        new LabelName("IVAN"),
                        SourceAuthorKind.PERSON,
                        new RealName("Иван Другой"),
                        new SourcePlace("Новоград", Language.RU, SourcePlaceKind.CITY)))
                .build());

        UUID person = origin("AUTHOR", "17");
        assertThat(jdbc.queryForObject("SELECT real_name FROM person WHERE id = ?", String.class, person))
                .isEqualTo("Иван Андреев");
        assertThat(cityOf(person)).isEqualTo(KNOWN_CITY);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM software_contribution c JOIN label l ON l.id = c.label_id"
                                + " WHERE l.person_id = ? AND l.name = 'IVAN'",
                        Integer.class,
                        person))
                .isEqualTo(3);
    }

    @Test
    void takesForThePersonOfTheArchiveAPersonOfTheSameNicknameAndFullRealName() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", KNOWN_CITY);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person(
                        "17", "IVAN", "Иван Андреев", new SourcePlace("Testgrad", Language.EN, SourcePlaceKind.CITY)))
                .build());

        assertThat(origin("AUTHOR", "17")).isEqualTo(ours);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM person WHERE added_by = ?", Integer.class, Importer.ID.value()))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT label_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .isEqualTo(labelOf(ours, "IVAN"));
    }

    @Test
    void comparesTheNicknameAndTheRealNameOfAPersonWhateverTheCase() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person("17", "ivan", "ИВАН АНДРЕЕВ", null))
                .build());

        assertThat(origin("AUTHOR", "17")).isEqualTo(ours);
    }

    @Test
    void makesANewPersonOfOneWhoseNicknameAloneIsThatOfAPersonOfTheArchive() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(
                        new SourceAuthor("17", new LabelName("IVAN"), SourceAuthorKind.PERSON, null, null),
                        person("18", "IVAN", "Иван Другой", null))
                .build());

        assertThat(origin("AUTHOR", "17")).isNotEqualTo(ours);
        assertThat(origin("AUTHOR", "18")).isNotEqualTo(ours).isNotEqualTo(origin("AUTHOR", "17"));
    }

    @Test
    void makesANewPersonOfOneWhoseRealNameIsNotFull() {
        UUID ours = ourPerson("Иван", "IVAN", null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person("17", "IVAN", "Иван", null))
                .build());

        assertThat(origin("AUTHOR", "17")).isNotEqualTo(ours);
    }

    @Test
    void makesANewPersonOfOneFromAnotherPlace() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", KNOWN_CITY);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person(
                        "17", "IVAN", "Иван Андреев", new SourcePlace("Новоград", Language.RU, SourcePlaceKind.CITY)))
                .build());

        assertThat(origin("AUTHOR", "17")).isNotEqualTo(ours);
    }

    @Test
    void makesANewPersonOfOneTwoPeopleOfTheArchiveMatch() {
        UUID one = ourPerson("Иван Андреев", "IVAN", null);
        UUID other = ourPerson("Иван Андреев", "IVAN", null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(person("17", "IVAN", "Иван Андреев", null))
                .build());

        assertThat(origin("AUTHOR", "17")).isNotIn(one, other);
    }

    @Test
    void neverTakesALabelOfASourceForAPersonOfTheArchive() {
        UUID ours = ourPerson("Иван Андреев", "IVAN", null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("IVAN")))
                .build());

        assertThat(jdbc.queryForObject(
                        "SELECT label_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .isNotEqualTo(labelOf(ours, "IVAN"));
    }

    @Test
    void takesForTheGroupOfTheArchiveAGroupOfTheSameNameWhateverItsCaseAndMarks() {
        UUID ours = ourGroup("EBO Soft", List.of(), KNOWN_CITY);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor(
                        "18",
                        new LabelName("e.b.o. soft"),
                        SourceAuthorKind.GROUP,
                        null,
                        new SourcePlace("Testgrad", Language.EN, SourcePlaceKind.CITY)))
                .build());

        assertThat(origin("GROUP", "18")).isEqualTo(ours);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM \"group\" WHERE added_by = ?", Integer.class, Importer.ID.value()))
                .isZero();
        assertThat(jdbc.queryForObject(
                        "SELECT group_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .isEqualTo(ours);
    }

    @Test
    void takesForTheGroupOfTheArchiveAGroupNamedAsOneOfItsLabels() {
        UUID ours = ourGroup("Ebo Software", List.of("EBOSOFT"), null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor("18", new LabelName("EBOSOFT"), SourceAuthorKind.GROUP, null, null))
                .build());

        assertThat(origin("GROUP", "18")).isEqualTo(ours);
    }

    @Test
    void takesForTheGroupOfTheArchiveALabelOfASourceOfTheSameName() {
        UUID ours = ourGroup("EBOSOFT", List.of(), null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(SourceAuthor.label(new LabelName("EboSoft")))
                .build());

        assertThat(jdbc.queryForObject(
                        "SELECT group_id FROM software_contribution WHERE software_id = ?",
                        UUID.class,
                        software("Elite")))
                .isEqualTo(ours);
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM label WHERE added_by = ?", Integer.class, Importer.ID.value()))
                .isZero();
    }

    @Test
    void makesANewGroupOfOneWhoseNameOnlyBeginsAGroupOfTheArchive() {
        UUID ours = ourGroup("SOFT123", List.of(), null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor("18", new LabelName("SOFT"), SourceAuthorKind.GROUP, null, null))
                .build());

        assertThat(origin("GROUP", "18")).isNotEqualTo(ours);
    }

    @Test
    void makesANewGroupOfOneFromAnotherPlace() {
        UUID ours = ourGroup("EBOSOFT", List.of(), KNOWN_CITY);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor(
                        "18",
                        new LabelName("EBOSOFT"),
                        SourceAuthorKind.GROUP,
                        null,
                        new SourcePlace("Новоград", Language.RU, SourcePlaceKind.CITY)))
                .build());

        assertThat(origin("GROUP", "18")).isNotEqualTo(ours);
    }

    @Test
    void makesANewGroupOfOneTwoGroupsOfTheArchiveMatch() {
        UUID one = ourGroup("EBOSOFT", List.of(), null);
        UUID other = ourGroup("Ebo Software", List.of("EBO-SOFT"), null);

        importProgram(program("1", "Elite", zip(Map.of("ELITE.ROM", ELITE_ROM)))
                .authors(new SourceAuthor("18", new LabelName("EBOSOFT"), SourceAuthorKind.GROUP, null, null))
                .build());

        assertThat(origin("GROUP", "18")).isNotIn(one, other);
    }

    private void importProgram(SourceProgram program) {
        ImportRunId run = new ImportRunId(UUID.randomUUID());
        runs.save(ImportRun.start(run, new ImportScope(ARCHIVE, null), nextStart()));
        handler.handle(new ImportProgramCommand(run, program));
    }

    private Instant nextStart() {
        started = started.plusSeconds(1);
        return started;
    }

    private SoftwareId ourSoftware(String title, byte[] file) {
        SoftwareId software = createSoftware.handle(new CreateSoftwareCommand(
                TestActors.ADMIN, new SoftwareTitle(title), null, null, VECTOR, Set.of(VECTOR_06C), Set.of()));
        createRelease.handle(new CreateReleaseCommand(
                TestActors.ADMIN,
                software,
                new ReleaseContent(null, null, ReleaseType.ORIGINAL, null, null),
                Set.of(),
                upload("ours.zip", file)));
        return software;
    }

    /** A person the archive has, added by an administrator before any import. */
    private UUID ourPerson(String realName, String nickname, @Nullable UUID city) {
        return createAuthor
                .handle(new CreateAuthorCommand(
                        TestActors.ADMIN,
                        new RealName(realName),
                        null,
                        List.of(new LabelDraft(null, new LabelName(nickname), true)),
                        locations(city)))
                .value();
    }

    /** A group the archive has, added by an administrator before any import. */
    private UUID ourGroup(String name, List<String> labels, @Nullable UUID city) {
        return createGroup
                .handle(new CreateGroupCommand(
                        TestActors.ADMIN,
                        new GroupName(name),
                        null,
                        Set.of(),
                        labels.stream()
                                .map(label -> new UnmarkedLabelDraft(null, new LabelName(label)))
                                .toList(),
                        locations(city)))
                .value();
    }

    private static List<LocationDraft> locations(@Nullable UUID city) {
        return city == null ? List.of() : List.of(new LocationDraft(null, new CityId(city), true));
    }

    private UUID labelOf(UUID person, String name) {
        return Objects.requireNonNull(
                jdbc.queryForObject("SELECT id FROM label WHERE person_id = ? AND name = ?", UUID.class, person, name));
    }

    private static SourceAuthor person(String id, String nickname, String realName, @Nullable SourcePlace place) {
        return new SourceAuthor(id, new LabelName(nickname), SourceAuthorKind.PERSON, new RealName(realName), place);
    }

    private ImportRunReport lastReport() {
        return reports.findLatest(null).orElseThrow();
    }

    /** The lines of the log of a run telling of one kind, in their order. */
    private static <T extends ImportRunLogEntry> List<T> entries(ImportRunReport report, Class<T> kind) {
        return report.log().stream()
                .map(ImportRunLogLine::entry)
                .filter(kind::isInstance)
                .map(kind::cast)
                .toList();
    }

    private String preservation(UUID software) {
        return jdbc.queryForObject("SELECT preservation FROM software WHERE id = ?", String.class, software);
    }

    private UUID software(String title) {
        return jdbc.queryForObject("SELECT id FROM software WHERE title = ?", UUID.class, title);
    }

    private UUID origin(String kind, String externalId) {
        return jdbc.queryForObject(
                "SELECT entity_id FROM external_origin WHERE origin = ? AND kind = ? AND external_id = ?",
                UUID.class,
                ARCHIVE,
                kind,
                externalId);
    }

    private UUID cityOf(UUID entity) {
        return jdbc.queryForObject("SELECT city_id FROM entity_location WHERE entity_id = ?", UUID.class, entity);
    }

    private List<String> labelCredits(UUID software) {
        return jdbc.queryForList(
                "SELECT l.name FROM software_contribution c JOIN label l ON l.id = c.label_id"
                        + " WHERE c.software_id = ? ORDER BY l.name",
                String.class,
                software);
    }

    private List<String> screenshots(UUID software) {
        return jdbc.queryForList(
                "SELECT file_name || ':' || size FROM software_screenshot WHERE software_id = ?",
                String.class,
                software);
    }

    private static ProgramBuilder program(String id, String title, byte[] file) {
        return new ProgramBuilder(id, title, upload("program-" + id + ".zip", file));
    }

    private static ScreenshotImage screenshot(String name, int size) {
        byte[] picture = Arrays.copyOf(PNG, size);
        return ScreenshotImage.of(
                Arrays.copyOf(picture, ScreenshotImage.HEAD_BYTES),
                size,
                new ScreenshotFileName(name),
                () -> new ByteArrayInputStream(picture));
    }

    private static ReleaseArchiveUpload upload(String name, byte[] content) {
        return new ReleaseArchiveUpload(name, content.length, () -> new ByteArrayInputStream(content));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] zip(Map<String, byte[]> files) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> file : new LinkedHashMap<>(files).entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue());
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** A program of the test source; whatever a test does not set, the source does not tell. */
    private static final class ProgramBuilder {

        private final String id;
        private final String title;
        private final ReleaseArchiveUpload file;
        private @Nullable String description;
        private Set<HardwareCode> hardware = Set.of(VECTOR_06C);
        private Set<HardwareCode> releaseHardware = Set.of();
        private Set<CategoryId> categories = Set.of();
        private List<SourceAuthor> authors = List.of();
        private List<ScreenshotImage> screenshots = List.of();
        private PreservationStatus preservation = PreservationStatus.UNKNOWN;
        private @Nullable List<SourceRelease> releases;
        private List<SoftwareLink> links = List.of();
        private SoftwareLineage lineage = SoftwareLineage.UNKNOWN;
        private List<SourceCompoEntry> compoEntries = List.of();
        private List<SourceWarning> warnings = List.of();

        private ProgramBuilder(String id, String title, ReleaseArchiveUpload file) {
            this.id = id;
            this.title = title;
            this.file = file;
        }

        ProgramBuilder description(String value) {
            description = value;
            return this;
        }

        ProgramBuilder hardware(HardwareCode... codes) {
            hardware = Set.of(codes);
            return this;
        }

        ProgramBuilder releaseHardware(HardwareCode... codes) {
            releaseHardware = Set.of(codes);
            return this;
        }

        ProgramBuilder categories(CategoryId... ids) {
            categories = Set.of(ids);
            return this;
        }

        ProgramBuilder authors(SourceAuthor... values) {
            authors = List.of(values);
            return this;
        }

        ProgramBuilder screenshots(ScreenshotImage... values) {
            screenshots = List.of(values);
            return this;
        }

        ProgramBuilder preservation(PreservationStatus value) {
            preservation = value;
            return this;
        }

        /** The releases of the program in place of its one release with the file it was made with. */
        ProgramBuilder releases(SourceRelease... values) {
            releases = List.of(values);
            return this;
        }

        ProgramBuilder links(SoftwareLink... values) {
            links = List.of(values);
            return this;
        }

        ProgramBuilder lineage(SoftwareLineage value) {
            lineage = value;
            return this;
        }

        ProgramBuilder compoEntries(SourceCompoEntry... values) {
            compoEntries = List.of(values);
            return this;
        }

        ProgramBuilder warnings(SourceWarning... values) {
            warnings = List.of(values);
            return this;
        }

        SourceProgram build() {
            return new SourceProgram(
                    ARCHIVE,
                    id,
                    new ExternalPage("https://test-archive.invalid/" + id),
                    new SoftwareTitle(title),
                    description == null ? null : new SoftwareDescription(description),
                    ReleaseDate.ofYear(Year.of(1987)),
                    preservation,
                    VECTOR,
                    hardware,
                    categories,
                    authors,
                    screenshots,
                    releases == null ? List.of(new SourceRelease(null, null, releaseHardware, file)) : releases,
                    links,
                    lineage,
                    compoEntries,
                    warnings);
        }
    }
}
