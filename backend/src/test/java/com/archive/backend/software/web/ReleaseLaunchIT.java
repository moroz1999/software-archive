package com.archive.backend.software.web;

import static com.archive.backend.user.TestActors.ADMIN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.software.app.CreateReleaseCommand;
import com.archive.backend.software.app.CreateReleaseHandler;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseContent;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.ReleaseType;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.read.ReleaseArchiveFileSource;
import com.archive.backend.user.TestActors;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.hamcrest.Matchers;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.util.DigestUtils;

/**
 * Starting a release in the emulator: which files start it, on which machine, and the bytes of one file of it. Release
 * files are parsed after the change that stored them commits, so every change here commits for real.
 */
@IntegrationTest
class ReleaseLaunchIT {

    private static final SoftwareId SOFTWARE = new SoftwareId(UUID.fromString("00000000-0000-0000-00f2-000000000001"));
    private static final byte[] ROM = "vector program".getBytes(StandardCharsets.UTF_8);
    private static final byte[] OTHER = "another program".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private CreateReleaseHandler createRelease;

    @Autowired
    private ReleaseArchiveFileSource archives;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void software() {
        TestActors.store(jdbc);
        jdbc.update("DELETE FROM software WHERE id = ?", SOFTWARE.value());
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by) VALUES (?, 'Elite', 'vector', ?)",
                SOFTWARE.value(),
                TestActors.ADMIN_ID.value());
    }

    @Test
    void listsEveryFileThatStartsAVectorReleaseInTheOrderOfTheTree() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("ELITE.COM", ROM);
        files.put("disk.fdd", ROM);
        files.put("readme.txt", ROM);
        files.put("elite.r0m", ROM);
        files.put("more/parts.zip", zip(Map.of("SECOND.ROM", ROM)));
        files.put("elite.vec", ROM);
        files.put("third.rom", ROM);
        ReleaseId release = create("elite.zip", zip(files));

        releases()
                .andExpect(jsonPath("$[0].launch.machine").value("vector"))
                .andExpect(jsonPath("$[0].launch.files[*].name")
                        .value(Matchers.contains(
                                "ELITE.COM", "disk.fdd", "elite.r0m", "SECOND.ROM", "elite.vec", "third.rom")))
                .andExpect(jsonPath("$[0].launch.files[3].id").value(idOf(release, "SECOND.ROM")));
    }

    @Test
    void aTapeStartsAVectorRelease() throws Exception {
        ReleaseId release = create("tape.zip", zip(Map.of("GAME.CAS", ROM, "readme.txt", ROM)));

        releases()
                .andExpect(jsonPath("$[0].launch.machine").value("vector"))
                .andExpect(jsonPath("$[0].launch.files[*].name").value(Matchers.contains("GAME.CAS")))
                .andExpect(jsonPath("$[0].launch.files[0].id").value(idOf(release, "GAME.CAS")));
    }

    @Test
    void aProgramUploadedWithoutAnArchiveStartsItsRelease() throws Exception {
        ReleaseId release = create("ELITE.ROM", ROM);

        releases()
                .andExpect(jsonPath("$[0].launch.files[*].name").value(Matchers.contains("ELITE.ROM")))
                .andExpect(jsonPath("$[0].launch.files[0].id").value(idOf(release, "ELITE.ROM")));
    }

    @Test
    void aReleaseForTheZ80ProcessorStartsOnTheMachineWithIt() throws Exception {
        jdbc.update("INSERT INTO software_hardware (software_id, hardware_code) VALUES (?, 'z80')", SOFTWARE.value());
        create("elite.rom", ROM);

        releases().andExpect(jsonPath("$[0].launch.machine").value("vector.z80"));
    }

    @Test
    void theProcessorStatedByTheReleaseItselfDecidesTheMachineToo() throws Exception {
        ReleaseId release = create("elite.rom", ROM);
        jdbc.update(
                "INSERT INTO software_release_hardware (release_id, hardware_code) VALUES (?, 'z80')", release.value());

        releases().andExpect(jsonPath("$[0].launch.machine").value("vector.z80"));
    }

    @Test
    void aReleaseWithNothingToStartHasNoLaunch() throws Exception {
        create("docs.zip", zip(Map.of("readme.txt", ROM)));

        releases().andExpect(jsonPath("$[0]", Matchers.hasEntry(Matchers.is("launch"), Matchers.nullValue())));
    }

    @Test
    void aReleaseWaitingForItsStructureHasNoLaunch() throws Exception {
        ReleaseId release = create("elite.rom", ROM);
        jdbc.update("DELETE FROM release_file WHERE release_id = ?", release.value());

        releases().andExpect(jsonPath("$[0]", Matchers.hasEntry(Matchers.is("launch"), Matchers.nullValue())));
    }

    @Test
    void aReleaseOfAPlatformNotEmulatedHasNoLaunch() throws Exception {
        platform("korvet");
        create("game.rom", ROM);

        releases().andExpect(jsonPath("$[0]", Matchers.hasEntry(Matchers.is("launch"), Matchers.nullValue())));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", textBlock = """
            -,                bk0010
            tape,             bk0010
            bk0010,           bk0010
            bk0010-01 floppy, bk0010
            bk0010 bk0011m,   bk0010
            bk0011m,          bk0011m
            bk0011,           bk0011m
            bk0010 basic,     bk0010.basic
            bk0011 basic,     bk0010.basic
            bk0010 focal,     bk0010.focal
            bk0011 focal,     bk0010.focal
            bk0010 smk512,    bk0010.smk512
            bk0011m smk512,   bk0011m.smk512
            smk512,           bk0011m.smk512
            azbk,             azbk
            bk0011m azbk,     azbk
            """)
    void theHardwareOfABkReleaseDecidesItsMachine(@Nullable String hardware, String machine) throws Exception {
        platform("bk");
        if (hardware != null) {
            hardware(hardware.split(" "));
        }
        create("game.bin", ROM);

        releases().andExpect(jsonPath("$[0].launch.machine").value(machine));
    }

    @Test
    void listsEveryFileThatStartsABkReleaseInTheOrderOfTheTree() throws Exception {
        platform("bk");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("GAME_DOC.BIN", ROM);
        files.put("GAME.BIN", ROM);
        files.put("GAME.COD", ROM);
        files.put("game.dsk", ROM);
        files.put("game.img", ROM);
        files.put("GAME.BKD", ROM);
        files.put("GAME.OVL", ROM);
        files.put("drive.hdi", ROM);
        files.put("GAME", ROM);
        files.put("readme.txt", ROM);
        create("game.zip", zip(files));

        releases()
                .andExpect(jsonPath("$[0].launch.files[*].name")
                        .value(Matchers.contains(
                                "GAME_DOC.BIN", "GAME.BIN", "GAME.COD", "game.dsk", "game.img", "GAME.BKD")));
    }

    @Test
    void aFocalReleaseStartsFromFocalProgramsToo() throws Exception {
        platform("bk");
        hardware("bk0010", "focal");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("STARS.BIN", ROM);
        files.put("STARS", ROM);
        files.put("STARS.FOC", ROM);
        create("stars.zip", zip(files));

        releases()
                .andExpect(jsonPath("$[0].launch.files[*].name")
                        .value(Matchers.contains("STARS.BIN", "STARS", "STARS.FOC")));
    }

    @Test
    void aBkReleaseWithOnlyAHardDiskHasNoLaunch() throws Exception {
        platform("bk");
        create("drive.hdi", ROM);

        releases().andExpect(jsonPath("$[0]", Matchers.hasEntry(Matchers.is("launch"), Matchers.nullValue())));
    }

    @Test
    void aBkTapeProgramComesWithTheFilesBesideItThatItMayLoad() throws Exception {
        platform("bk");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("monty/BA.OVL", ROM);
        files.put("monty/MONTY.BIN", ROM);
        files.put("monty/LEVEL1", ROM);
        files.put("monty/readme.txt", ROM);
        files.put("monty/screen.PNG", ROM);
        files.put("monty/more.zip", zip(Map.of("INSIDE.OVL", ROM)));
        files.put("monty/maps/MAP.OVL", ROM);
        files.put("ELSEWHERE.OVL", ROM);
        ReleaseId release = create("monty.zip", zip(files));

        releases()
                .andExpect(jsonPath("$[0].launch.files[0].name").value("MONTY.BIN"))
                .andExpect(jsonPath("$[0].launch.files[0].companions[*].name")
                        .value(Matchers.contains("BA.OVL", "LEVEL1")))
                .andExpect(jsonPath("$[0].launch.files[0].companions[0].id").value(idOf(release, "BA.OVL")));
    }

    @Test
    void aBkDiskHasNoCompanions() throws Exception {
        platform("bk");
        create("disk.zip", zip(Map.of("GAME.BKD", ROM, "GAME.OVL", OTHER)));

        releases().andExpect(jsonPath("$[0].launch.files[0].companions").value(Matchers.empty()));
    }

    @Test
    void aBkProgramUploadedWithoutAnArchiveHasNoCompanions() throws Exception {
        platform("bk");
        create("GAME.BIN", ROM);

        releases().andExpect(jsonPath("$[0].launch.files[0].companions").value(Matchers.empty()));
    }

    @Test
    void aVectorProgramHasNoCompanions() throws Exception {
        create("elite.zip", zip(Map.of("ELITE.ROM", ROM, "LEVELS.DAT", OTHER)));

        releases().andExpect(jsonPath("$[0].launch.files[0].companions").value(Matchers.empty()));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", textBlock = """
            -,             agat-9
            agat-9,        agat-9
            agat-7 agat-9, agat-9
            agat-7,        agat-7
            """)
    void theHardwareOfAnAgatReleaseDecidesItsMachine(@Nullable String hardware, String machine) throws Exception {
        agat();
        if (hardware != null) {
            hardware(hardware.split(" "));
        }
        create("game.dsk", ROM);

        releases().andExpect(jsonPath("$[0].launch.machine").value(machine));
    }

    @Test
    void anAgatReleaseStartsFromItsFloppyDisksAlone() throws Exception {
        agat();
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("flux.hfe", ROM);
        files.put("tracks.mfm", ROM);
        files.put("short.nic", ROM);
        files.put("nibbles.nib", ROM);
        files.put("prodos.po", ROM);
        files.put("dos.do", ROM);
        files.put("GAME_DOC.DSK", ROM);
        files.put("agat.aim", ROM);
        files.put("GAME.BIN", ROM);
        files.put("readme.txt", ROM);
        create("game.zip", zip(files));

        releases()
                .andExpect(jsonPath("$[0].launch.files[*].name")
                        .value(Matchers.contains(
                                "flux.hfe",
                                "tracks.mfm",
                                "short.nic",
                                "nibbles.nib",
                                "prodos.po",
                                "dos.do",
                                "GAME_DOC.DSK",
                                "agat.aim")))
                .andExpect(jsonPath("$[0].launch.files[0].companions").value(Matchers.empty()));
    }

    @Test
    void anAgatReleaseWithoutAFloppyDiskHasNoLaunch() throws Exception {
        agat();
        create("game.bin", ROM);

        releases().andExpect(jsonPath("$[0]", Matchers.hasEntry(Matchers.is("launch"), Matchers.nullValue())));
    }

    @Test
    void unpacksAFileOfAnArchive() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("first/ELITE.ROM", OTHER);
        files.put("second/GAME.ROM", ROM);
        ReleaseId release = create("elite.zip", zip(files));

        fileContent(release, idOf(release, "GAME.ROM"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/octet-stream"))
                .andExpect(content().bytes(ROM));
    }

    @Test
    void tellsApartFilesOfOneNameInDifferentDirectories() throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("first/ELITE.ROM", OTHER);
        files.put("second/ELITE.ROM", ROM);
        ReleaseId release = create("elite.zip", zip(files));
        String second = jdbc.queryForObject("""
                SELECT f.id::text FROM release_file f JOIN release_file p ON p.id = f.parent_id
                WHERE f.release_id = ? AND p.file_name = 'second'
                """, String.class, release.value());

        fileContent(release, Objects.requireNonNull(second)).andExpect(content().bytes(ROM));
    }

    @Test
    void unpacksAFileOfAnArchiveInsideAnArchive() throws Exception {
        ReleaseId release = create("elite.zip", zip(Map.of("parts.bin", zip(Map.of("dir/ELITE.ROM", ROM)))));

        fileContent(release, idOf(release, "ELITE.ROM"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(ROM));
    }

    @ParameterizedTest
    @ValueSource(strings = {"release-rar4.rar", "release-rar5.rar", "release-solid.7z"})
    void unpacksTheSameBytesItsDigestWasTakenOfFromRarAnd7z(String archive) throws Exception {
        ReleaseId release = create(archive, resource(archive));
        Map<String, Object> file = jdbc.queryForMap(
                "SELECT id::text AS id, md5 FROM release_file WHERE release_id = ? AND NOT directory AND parent_id IS NOT NULL ORDER BY position DESC LIMIT 1",
                release.value());

        byte[] unpacked = fileContent(release, (String) Objects.requireNonNull(file.get("id")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertThat(DigestUtils.md5DigestAsHex(unpacked)).isEqualTo(file.get("md5"));
    }

    @Test
    void givesAFileUploadedWithoutAnArchiveAsItIs() throws Exception {
        ReleaseId release = create("ELITE.ROM", ROM);

        fileContent(release, idOf(release, "ELITE.ROM"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(ROM));
    }

    @Test
    void givesAnArchiveItselfPackedWhenItsOwnIdIsAsked() throws Exception {
        byte[] archive = zip(Map.of("ELITE.ROM", ROM));
        ReleaseId release = create("elite.zip", archive);

        fileContent(release, idOf(release, "elite.zip"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(archive));
    }

    @Test
    void aDirectoryHasNoContent() throws Exception {
        ReleaseId release = create("elite.zip", zip(Map.of("games/ELITE.ROM", ROM)));

        notFound(fileContent(release, idOf(release, "games")));
    }

    @Test
    void anUnknownFileIsNotFound() throws Exception {
        ReleaseId release = create("elite.rom", ROM);

        notFound(fileContent(release, UUID.randomUUID().toString()));
    }

    @Test
    void aFileOfAnotherReleaseIsNotFound() throws Exception {
        ReleaseId release = create("elite.rom", ROM);
        ReleaseId other = create("other.rom", OTHER);

        notFound(fileContent(release, idOf(other, "other.rom")));
    }

    @Test
    void aFileWhoseReleaseFileIsGoneFromTheStorageIsNotFound() throws Exception {
        ReleaseId release = create("elite.zip", zip(Map.of("ELITE.ROM", ROM)));
        Files.delete(
                archives.find(SOFTWARE.value(), release.value()).orElseThrow().path());

        fileContent(release, idOf(release, "ELITE.ROM"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("release.archive-not-found"));
    }

    @Test
    void aMalformedFileIdIsABadRequest() throws Exception {
        ReleaseId release = create("elite.rom", ROM);

        fileContent(release, "elite.rom").andExpect(status().isBadRequest());
    }

    private void platform(String code) {
        jdbc.update("UPDATE software SET platform_code = ? WHERE id = ?", code, SOFTWARE.value());
    }

    /** The computers of the Agat are added to the reference book by administrators, not by a migration. */
    private void agat() {
        platform("agat");
        for (String code : new String[] {"agat-7", "agat-9"}) {
            jdbc.update(
                    "INSERT INTO hardware (code, hardware_group) VALUES (?, 'computers') ON CONFLICT DO NOTHING", code);
            jdbc.update(
                    "INSERT INTO hardware_name (hardware_code, language, name) VALUES (?, 'ru', ?) ON CONFLICT DO NOTHING",
                    code,
                    code);
            jdbc.update(
                    "INSERT INTO hardware_platform (hardware_code, platform_code) VALUES (?, 'agat') ON CONFLICT DO NOTHING",
                    code);
        }
    }

    private void hardware(String... codes) {
        for (String code : codes) {
            jdbc.update(
                    "INSERT INTO software_hardware (software_id, hardware_code) VALUES (?, ?)", SOFTWARE.value(), code);
        }
    }

    private static void notFound(ResultActions answer) throws Exception {
        answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("release.file-not-found"));
    }

    private ResultActions releases() throws Exception {
        return mvc.perform(get("/api/software/{id}/releases", SOFTWARE.value())).andExpect(status().isOk());
    }

    private ResultActions fileContent(ReleaseId release, String file) throws Exception {
        return mvc.perform(get(
                "/api/software/{softwareId}/releases/{releaseId}/files/{fileId}/content",
                SOFTWARE.value(),
                release.value(),
                file));
    }

    private String idOf(ReleaseId release, String name) {
        return Objects.requireNonNull(jdbc.queryForObject(
                "SELECT id::text FROM release_file WHERE release_id = ? AND file_name = ?",
                String.class,
                release.value(),
                name));
    }

    private ReleaseId create(String name, byte[] content) {
        return createRelease.handle(new CreateReleaseCommand(
                ADMIN,
                SOFTWARE,
                new ReleaseContent(null, null, ReleaseType.ORIGINAL, null, null),
                Set.of(),
                new ReleaseArchiveUpload(name, content.length, () -> new ByteArrayInputStream(content))));
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = ReleaseLaunchIT.class.getResourceAsStream("/release-files/" + name)) {
            return Objects.requireNonNull(in).readAllBytes();
        }
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                ZipEntry entry = new ZipEntry(file.getKey());
                entry.setTime(0);
                zip.putNextEntry(entry);
                zip.write(file.getValue());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
