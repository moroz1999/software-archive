package com.archive.backend.software.web;

import static com.archive.backend.user.TestActors.ADDED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryUnknownException;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.HardwareUnknownException;
import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.hardware.domain.PlatformUnknownException;
import com.archive.backend.shared.config.SecurityConfig;
import com.archive.backend.shared.config.WebConfig;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.shared.read.ExternalOrigin;
import com.archive.backend.shared.web.ApiExceptionHandler;
import com.archive.backend.software.app.CreateSoftwareCommand;
import com.archive.backend.software.app.CreateSoftwareHandler;
import com.archive.backend.software.app.DeleteSoftwareCommand;
import com.archive.backend.software.app.DeleteSoftwareHandler;
import com.archive.backend.software.app.GetSoftwareHandler;
import com.archive.backend.software.app.GetSoftwareQuery;
import com.archive.backend.software.app.ListCompilationProgramsHandler;
import com.archive.backend.software.app.ListLatestSoftwareHandler;
import com.archive.backend.software.app.ListLatestSoftwareQuery;
import com.archive.backend.software.app.ListSoftwareReleasesHandler;
import com.archive.backend.software.app.ListSoftwareReleasesQuery;
import com.archive.backend.software.app.LookupSoftwareTitlesHandler;
import com.archive.backend.software.app.UpdateSoftwareCommand;
import com.archive.backend.software.app.UpdateSoftwareHandler;
import com.archive.backend.software.domain.LineageKind;
import com.archive.backend.software.domain.LineageReliability;
import com.archive.backend.software.domain.LineageRework;
import com.archive.backend.software.domain.LineageSource;
import com.archive.backend.software.domain.PreservationStatus;
import com.archive.backend.software.domain.ReleaseDate;
import com.archive.backend.software.domain.SoftwareDescription;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareInstructions;
import com.archive.backend.software.domain.SoftwareLineage;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.domain.SoftwarePlatformLockedException;
import com.archive.backend.software.domain.SoftwareTitle;
import com.archive.backend.software.read.LineageDetails;
import com.archive.backend.software.read.SoftwareCategory;
import com.archive.backend.software.read.SoftwareCategoryStep;
import com.archive.backend.software.read.SoftwareDetails;
import com.archive.backend.software.read.SoftwareHardware;
import com.archive.backend.software.read.SoftwarePlatform;
import com.archive.backend.software.read.SoftwareRelease;
import com.archive.backend.software.read.SoftwareScreenshot;
import com.archive.backend.software.read.SoftwareSource;
import com.archive.backend.software.read.SoftwareSummary;
import com.archive.backend.software.web.mapper.SoftwareWebMapperImpl;
import com.archive.backend.user.domain.Actor;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SoftwareController.class)
@Import({SecurityConfig.class, WebConfig.class, SoftwareWebMapperImpl.class, ApiExceptionHandler.class})
class SoftwareControllerTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CATEGORY = UUID.fromString("00000000-0000-0000-0000-000000000021");
    private static final UUID GAMES = UUID.fromString("00000000-0000-0000-0000-000000000020");
    private static final UUID RELEASE = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final PlatformCode VECTOR = new PlatformCode("vector");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListLatestSoftwareHandler latestHandler;

    @MockitoBean
    private GetSoftwareHandler getHandler;

    @MockitoBean
    private ListSoftwareReleasesHandler releasesHandler;

    @MockitoBean
    private ListCompilationProgramsHandler compilationProgramsHandler;

    @MockitoBean
    private LookupSoftwareTitlesHandler lookupHandler;

    @MockitoBean
    private CreateSoftwareHandler createHandler;

    @MockitoBean
    private UpdateSoftwareHandler updateHandler;

    @MockitoBean
    private DeleteSoftwareHandler deleteHandler;

    @Test
    void listsTheLatestSoftwareOfAPlatform() throws Exception {
        when(latestHandler.handle(new ListLatestSoftwareQuery(new PlatformCode("msx"), PageRequest.of(0, 12))))
                .thenReturn(new PageImpl<>(List.of(new SoftwareSummary(ID, "Title", null)), PageRequest.of(0, 12), 1));

        mvc.perform(get("/api/software/latest").param("platform", "msx").param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Title"));
    }

    @Test
    void listsTheLatestSoftware() throws Exception {
        when(latestHandler.handle(new ListLatestSoftwareQuery(null, PageRequest.of(0, 12))))
                .thenReturn(new PageImpl<>(List.of(new SoftwareSummary(ID, "Title", null)), PageRequest.of(0, 12), 1));

        mvc.perform(get("/api/software/latest").param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
                .andExpect(jsonPath("$.content[0].title").value("Title"))
                .andExpect(jsonPath("$.page.size").value(12));
    }

    @Test
    void sendsTheScreenshotsAndTheMakersTheCardsOfTheLatestSoftwareShow() throws Exception {
        UUID shot = UUID.fromString("00000000-0000-0000-0055-000000000001");
        when(latestHandler.handle(new ListLatestSoftwareQuery(null, PageRequest.of(0, 12))))
                .thenReturn(new PageImpl<>(
                        List.of(new SoftwareSummary(
                                ID, "Title", null, List.of(new SoftwareScreenshot(shot, "a9c")), List.of("Ultimate"))),
                        PageRequest.of(0, 12),
                        1));

        mvc.perform(get("/api/software/latest").param("size", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].screenshots[0].id").value(shot.toString()))
                .andExpect(jsonPath("$.content[0].screenshots[0].url").value("/api/screenshots/a9c/" + shot))
                .andExpect(jsonPath("$.content[0].screenshots[0].format").value("a9c"))
                .andExpect(jsonPath("$.content[0].madeBy[0]").value("Ultimate"));
    }

    @Test
    void sendsTheScreenshotsOfEachRelease() throws Exception {
        UUID shot = UUID.fromString("00000000-0000-0000-0055-000000000002");
        when(releasesHandler.handle(new ListSoftwareReleasesQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(List.of(new SoftwareRelease(
                        RELEASE,
                        "Elite AY",
                        null,
                        "mod",
                        null,
                        null,
                        List.of(),
                        List.of(new SoftwareScreenshot(shot, "a9c")),
                        ADDED,
                        null,
                        false)));

        mvc.perform(get("/api/software/{id}/releases", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].screenshots[0].id").value(shot.toString()))
                .andExpect(jsonPath("$[0].screenshots[0].url").value("/api/screenshots/a9c/" + shot))
                .andExpect(jsonPath("$[0].screenshots[0].format").value("a9c"));
    }

    @Test
    void returnsOneSoftware() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        "Space trading",
                        "1985-09-20",
                        new SoftwarePlatform("vector", "Vector"),
                        List.of(new SoftwareHardware("vector06c", "Vector-06C", "computers", "Computers", 1)),
                        List.of(),
                        ADDED));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.title").value("Elite"))
                .andExpect(jsonPath("$.description").value("Space trading"))
                .andExpect(jsonPath("$.releaseDate").value("1985-09-20"))
                .andExpect(jsonPath("$.preservation").value("unknown"))
                .andExpect(jsonPath("$.credits").isArray())
                .andExpect(jsonPath("$.publishers").doesNotExist())
                .andExpect(jsonPath("$.developers").doesNotExist());
    }

    @Test
    void returnsThePagesOfTheArchivesTheSoftwareWasImportedFromAndItsIdsThere() throws Exception {
        String page = "https://vektor-06c.ru/programmnoe-obespechenie/arkadnye-igry/elite/";
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        null,
                        null,
                        null,
                        "unknown",
                        new SoftwarePlatform("vector", "Vector"),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(new SoftwareSource("vektor-06c.ru", page)),
                        List.of(new ExternalOrigin("vektor-06c.ru", "7", page)),
                        ADDED,
                        null,
                        false));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[0].archive").value("vektor-06c.ru"))
                .andExpect(jsonPath("$.sources[0].url").value(page))
                .andExpect(jsonPath("$.origins[0].origin").value("vektor-06c.ru"))
                .andExpect(jsonPath("$.origins[0].externalId").value("7"))
                .andExpect(jsonPath("$.origins[0].url").value(page));
    }

    @Test
    void returnsTheInstructionsOfTheSoftwareApartFromItsDescription() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        "Space trading",
                        "Press Space to start.",
                        null,
                        "unknown",
                        new SoftwarePlatform("vector", "Vector"),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        ADDED,
                        null,
                        false));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Space trading"))
                .andExpect(jsonPath("$.instructions").value("Press Space to start."));
    }

    @Test
    void createsAndUpdatesSoftwareWithItsInstructions() throws Exception {
        String body = "{\"title\":\"Elite\",\"platform\":\"vector\",\"instructions\":\"Press Space to start.\"}";
        mvc.perform(
                post("/api/software").contentType(MediaType.APPLICATION_JSON).content(body));
        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());

        ArgumentCaptor<CreateSoftwareCommand> created = ArgumentCaptor.forClass(CreateSoftwareCommand.class);
        verify(createHandler).handle(created.capture());
        assertThat(created.getValue().instructions()).isEqualTo(new SoftwareInstructions("Press Space to start."));
        ArgumentCaptor<UpdateSoftwareCommand> updated = ArgumentCaptor.forClass(UpdateSoftwareCommand.class);
        verify(updateHandler).handle(updated.capture());
        assertThat(updated.getValue().instructions()).isEqualTo(new SoftwareInstructions("Press Space to start."));
    }

    @Test
    void returnsTheLineageOfTheSoftwareAndAnUnknownOneAsEmpty() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(detailsWithLineage(new LineageDetails(
                        "port-with-changes",
                        "reliable",
                        List.of("graphics-and-sound-changed"),
                        "Elite (Acornsoft, 1984), BBC Micro")));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineage.kind").value("port-with-changes"))
                .andExpect(jsonPath("$.lineage.reliability").value("reliable"))
                .andExpect(jsonPath("$.lineage.rework[0]").value("graphics-and-sound-changed"))
                .andExpect(jsonPath("$.lineage.source").value("Elite (Acornsoft, 1984), BBC Micro"));

        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(detailsWithLineage(LineageDetails.UNKNOWN));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(jsonPath("$.lineage.kind").value(nullValue()))
                .andExpect(jsonPath("$.lineage.reliability").value(nullValue()))
                .andExpect(jsonPath("$.lineage.rework").isEmpty())
                .andExpect(jsonPath("$.lineage.source").value(nullValue()));
    }

    @Test
    void createsAndUpdatesSoftwareWithItsLineage() throws Exception {
        String body = """
                {"title": "Elite", "platform": "vector", "lineage": {"kind": "remake", "reliability": "assumption",
                 "rework": ["new-levels-added", "new-implementation"], "source": "Elite, BBC Micro"}}""";
        mvc.perform(
                post("/api/software").contentType(MediaType.APPLICATION_JSON).content(body));
        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNoContent());

        SoftwareLineage remake = new SoftwareLineage(
                LineageKind.REMAKE,
                LineageReliability.ASSUMPTION,
                Set.of(LineageRework.NEW_LEVELS_ADDED, LineageRework.NEW_IMPLEMENTATION),
                new LineageSource("Elite, BBC Micro"));
        ArgumentCaptor<CreateSoftwareCommand> created = ArgumentCaptor.forClass(CreateSoftwareCommand.class);
        verify(createHandler).handle(created.capture());
        assertThat(created.getValue().lineage()).isEqualTo(remake);
        ArgumentCaptor<UpdateSoftwareCommand> updated = ArgumentCaptor.forClass(UpdateSoftwareCommand.class);
        verify(updateHandler).handle(updated.capture());
        assertThat(updated.getValue().lineage()).isEqualTo(remake);
    }

    @Test
    void takesAMissingLineageAsAnUnknownOne() throws Exception {
        mvc.perform(post("/api/software")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"lineage\":null}"));

        ArgumentCaptor<CreateSoftwareCommand> created = ArgumentCaptor.forClass(CreateSoftwareCommand.class);
        verify(createHandler).handle(created.capture());
        assertThat(created.getValue().lineage()).isEqualTo(SoftwareLineage.UNKNOWN);
    }

    @Test
    void answers400ForALineageBreakingItsRules() throws Exception {
        for (String[] refused : new String[][] {
            {"{\"kind\": \"conversion\", \"rework\": []}", "software.lineage-kind-invalid"},
            {"{\"kind\": \"port\", \"reliability\": \"maybe\", \"rework\": []}", "software.lineage-reliability-invalid"
            },
            {"{\"kind\": \"port\", \"rework\": [\"sound-added\"]}", "software.lineage-rework-invalid"},
            {"{\"reliability\": \"reliable\", \"rework\": []}", "software.lineage-kind-required"},
            {"{\"rework\": [\"new-levels-added\"]}", "software.lineage-kind-required"},
            {"{\"rework\": [], \"source\": \" \"}", "software.lineage-source-invalid"}
        }) {
            mvc.perform(post("/api/software")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"lineage\":" + refused[0] + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(refused[1]));
        }
    }

    private static SoftwareDetails detailsWithLineage(LineageDetails lineage) {
        return new SoftwareDetails(
                ID,
                "Elite",
                null,
                null,
                null,
                "unknown",
                new SoftwarePlatform("vector", "Vector"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                ADDED,
                null,
                false,
                List.of(),
                List.of(),
                List.of(),
                lineage);
    }

    @Test
    void tellsWhetherTheActorMayChangeTheSoftware() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                                ID,
                                "Elite",
                                null,
                                null,
                                new SoftwarePlatform("vector", "Vector"),
                                List.of(),
                                List.of(),
                                ADDED)
                        .withCanChange(true));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canChange").value(true))
                .andExpect(jsonPath("$.addedBy").doesNotExist());
    }

    @Test
    void returnsThePlatformAndTheHardwareOfOneSoftware() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        null,
                        null,
                        new SoftwarePlatform("vector", "Vector"),
                        List.of(new SoftwareHardware("vector06c", "Vector-06C", "computers", "Computers", 1)),
                        List.of(),
                        ADDED));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform.code").value("vector"))
                .andExpect(jsonPath("$.platform.name").value("Vector"))
                .andExpect(jsonPath("$.hardware[0].code").value("vector06c"))
                .andExpect(jsonPath("$.hardware[0].name").value("Vector-06C"))
                .andExpect(jsonPath("$.hardware[0].group").value("computers"))
                .andExpect(jsonPath("$.hardware[0].groupName").value("Computers"));
    }

    @Test
    void returnsSoftwareAndItsReleasesInTheLanguageAskedFor() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.RU)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        null,
                        null,
                        new SoftwarePlatform("vector", "Вектор"),
                        List.of(new SoftwareHardware("tape", "Магнитофон", "storage", "Носители", 2)),
                        List.of(),
                        ADDED));
        when(releasesHandler.handle(new ListSoftwareReleasesQuery(Actor.anonymous(), new SoftwareId(ID), Language.RU)))
                .thenReturn(List.of(new SoftwareRelease(
                        RELEASE,
                        "Elite",
                        null,
                        "mod",
                        null,
                        null,
                        List.of(new SoftwareHardware("floppy", "Дискета", "storage", "Носители", 2)),
                        ADDED)));

        mvc.perform(get("/api/software/{id}", ID).header("Accept-Language", "ru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platform.name").value("Вектор"))
                .andExpect(jsonPath("$.hardware[0].name").value("Магнитофон"));
        mvc.perform(get("/api/software/{id}/releases", ID).header("Accept-Language", "ru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hardware[0].name").value("Дискета"));
    }

    @Test
    void listsTheReleasesOfOneSoftware() throws Exception {
        when(releasesHandler.handle(new ListSoftwareReleasesQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(List.of(new SoftwareRelease(
                        RELEASE,
                        "Elite AY",
                        "1.1",
                        "mod",
                        "1990-03-01",
                        "With AY music",
                        List.of(new SoftwareHardware("ay8910", "AY-3-8910", "sound", "Sound", 4)),
                        ADDED)));

        mvc.perform(get("/api/software/{id}/releases", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(RELEASE.toString()))
                .andExpect(jsonPath("$[0].title").value("Elite AY"))
                .andExpect(jsonPath("$[0].version").value("1.1"))
                .andExpect(jsonPath("$[0].type").value("mod"))
                .andExpect(jsonPath("$[0].releaseDate").value("1990-03-01"));
    }

    @Test
    void sendsTheDescriptionAndTheHardwareOfARelease() throws Exception {
        when(releasesHandler.handle(new ListSoftwareReleasesQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(List.of(new SoftwareRelease(
                        RELEASE,
                        "Elite AY",
                        null,
                        "mod",
                        null,
                        "With AY music",
                        List.of(new SoftwareHardware("ay8910", "AY-3-8910", "sound", "Sound", 4)),
                        ADDED)));

        mvc.perform(get("/api/software/{id}/releases", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("With AY music"))
                .andExpect(jsonPath("$[0].hardware[0].code").value("ay8910"))
                .andExpect(jsonPath("$[0].hardware[0].group").value("sound"));
    }

    @Test
    void answers404ForTheReleasesOfUnknownSoftware() throws Exception {
        when(releasesHandler.handle(any(ListSoftwareReleasesQuery.class))).thenThrow(new SoftwareNotFoundException());

        mvc.perform(get("/api/software/{id}/releases", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void answers404ForUnknownSoftware() throws Exception {
        when(getHandler.handle(any(GetSoftwareQuery.class))).thenThrow(new SoftwareNotFoundException());

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void answers400ForAMalformedId() throws Exception {
        mvc.perform(get("/api/software/{id}", "not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void createsSoftware() throws Exception {
        when(createHandler.handle(new CreateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareTitle("Elite"),
                        new SoftwareDescription("Space trading"),
                        ReleaseDate.ofDay(LocalDate.of(1985, 9, 20)),
                        VECTOR,
                        Set.of(),
                        Set.of())))
                .thenReturn(new SoftwareId(ID));

        mvc.perform(
                        post("/api/software")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"title\":\"Elite\",\"description\":\"Space trading\",\"releaseDate\":\"1985-09-20\",\"platform\":\"vector\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/software/" + ID))
                .andExpect(jsonPath("$.id").value(ID.toString()));
    }

    @Test
    void createsSoftwareWithItsPreservationStatus() throws Exception {
        when(createHandler.handle(new CreateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareTitle("Elite"),
                        null,
                        null,
                        VECTOR,
                        Set.of(),
                        Set.of(),
                        List.of(),
                        PreservationStatus.MISSING_IN_ACTION)))
                .thenReturn(new SoftwareId(ID));

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"title\":\"Elite\",\"platform\":\"vector\",\"preservation\":\"missing-in-action\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void answers400ForAnUnknownPreservationStatus() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"preservation\":\"lost\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesThePreservationStatusOfSoftware() throws Exception {
        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"preservation\":\"donationware\"}"))
                .andExpect(status().isNoContent());

        verify(updateHandler)
                .handle(new UpdateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareId(ID),
                        new SoftwareTitle("Elite"),
                        null,
                        null,
                        VECTOR,
                        Set.of(),
                        Set.of(),
                        List.of(),
                        PreservationStatus.DONATIONWARE));
    }

    @Test
    void createsSoftwareOfWhichOnlyTheYearIsKnown() throws Exception {
        when(createHandler.handle(new CreateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareTitle("Elite"),
                        null,
                        ReleaseDate.ofYear(Year.of(1985)),
                        VECTOR,
                        Set.of(),
                        Set.of())))
                .thenReturn(new SoftwareId(ID));

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"releaseDate\":\"1985\",\"platform\":\"vector\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void answers400ForAReleaseDateThatIsNeitherAYearNorADay() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"releaseDate\":\"1985-13-01\",\"platform\":\"vector\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("release-date.invalid"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void createsSoftwareWithoutOptionalFields() throws Exception {
        when(createHandler.handle(new CreateSoftwareCommand(
                        Actor.anonymous(), new SoftwareTitle("Elite"), null, null, VECTOR, Set.of(), Set.of())))
                .thenReturn(new SoftwareId(ID));

        mvc.perform(
                        post("/api/software")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"title\":\"Elite\",\"description\":null,\"releaseDate\":null,\"platform\":\"vector\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void answers400ForAMissingPlatform() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("platform.required"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers400ForACreditOfAnUnknownType() throws Exception {
        when(createHandler.handle(any(CreateSoftwareCommand.class))).thenReturn(new SoftwareId(ID));

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Elite",
                                  "platform": "vector",
                                  "credits": [
                                    {"id": "00000000-0000-0000-0003-000000000001", "type": "software"}
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("software.reference-type-invalid"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers400ForACreditWithoutAnId() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Elite",
                                  "platform": "vector",
                                  "credits": [{"type": "group"}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("software.reference-id-required"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers400ForAnUnknownPlatform() throws Exception {
        when(createHandler.handle(any(CreateSoftwareCommand.class))).thenThrow(new PlatformUnknownException());

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"zx\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("software.platform-unknown"));
    }

    @Test
    void answers400ForABlankTitle() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.required"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers400ForAMissingTitle() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.required"));
    }

    @Test
    void answers400ForATooLongTitle() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("title.too-long"));
    }

    @Test
    void answers400ForMalformedJson() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updatesSoftware() throws Exception {
        mvc.perform(
                        put("/api/software/{id}", ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"title\":\"Elite Plus\",\"description\":null,\"releaseDate\":\"1987-01-01\",\"platform\":\"vector\",\"hardware\":[\"vector06c\",\"ay8910\"]}"))
                .andExpect(status().isNoContent());

        verify(updateHandler)
                .handle(new UpdateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareId(ID),
                        new SoftwareTitle("Elite Plus"),
                        null,
                        ReleaseDate.ofDay(LocalDate.of(1987, 1, 1)),
                        VECTOR,
                        Set.of(new HardwareCode("vector06c"), new HardwareCode("ay8910")),
                        Set.of()));
    }

    @Test
    void answers404WhenUpdatingUnknownSoftware() throws Exception {
        doThrow(new SoftwareNotFoundException()).when(updateHandler).handle(any(UpdateSoftwareCommand.class));

        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void deletesSoftware() throws Exception {
        mvc.perform(delete("/api/software/{id}", ID)).andExpect(status().isNoContent());

        verify(deleteHandler).handle(new DeleteSoftwareCommand(Actor.anonymous(), new SoftwareId(ID)));
    }

    @Test
    void answers404WhenDeletingUnknownSoftware() throws Exception {
        doThrow(new SoftwareNotFoundException()).when(deleteHandler).handle(any(DeleteSoftwareCommand.class));

        mvc.perform(delete("/api/software/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void answers422ForAPlatformLockedByHardware() throws Exception {
        doThrow(new SoftwarePlatformLockedException()).when(updateHandler).handle(any(UpdateSoftwareCommand.class));

        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"bk\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("software.platform-locked"))
                .andExpect(jsonPath("$.errors[0].field").value("platform"));
    }

    @Test
    void answers400ForAMalformedHardwareCode() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"hardware\":[\"AY!\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("hardware.code-invalid"));
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers422ForHardwareOfAnotherPlatform() throws Exception {
        when(createHandler.handle(any(CreateSoftwareCommand.class))).thenThrow(new HardwareUnknownException());

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"hardware\":[\"bk0011m\"]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("hardware.unknown"))
                .andExpect(jsonPath("$.errors[0].field").value("hardware"));
    }

    @Test
    void returnsTheCategoriesOfOneSoftware() throws Exception {
        when(getHandler.handle(new GetSoftwareQuery(Actor.anonymous(), new SoftwareId(ID), Language.EN)))
                .thenReturn(new SoftwareDetails(
                        ID,
                        "Elite",
                        null,
                        null,
                        new SoftwarePlatform("vector", "Vector"),
                        List.of(),
                        List.of(new SoftwareCategory(
                                CATEGORY,
                                "Trading",
                                List.of(
                                        new SoftwareCategoryStep(GAMES, "Games"),
                                        new SoftwareCategoryStep(CATEGORY, "Trading")))),
                        ADDED));

        mvc.perform(get("/api/software/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0].id").value(CATEGORY.toString()))
                .andExpect(jsonPath("$.categories[0].title").value("Trading"))
                .andExpect(jsonPath("$.categories[0].branch[0].id").value(GAMES.toString()))
                .andExpect(jsonPath("$.categories[0].branch[0].title").value("Games"))
                .andExpect(jsonPath("$.categories[0].branch[1].title").value("Trading"));
    }

    @Test
    void createsSoftwareInCategories() throws Exception {
        when(createHandler.handle(new CreateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareTitle("Elite"),
                        null,
                        null,
                        VECTOR,
                        Set.of(),
                        Set.of(new CategoryId(CATEGORY)))))
                .thenReturn(new SoftwareId(ID));

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"categories\":[\"" + CATEGORY + "\"]}"))
                .andExpect(status().isCreated());
    }

    @Test
    void movesSoftwareToOtherCategories() throws Exception {
        mvc.perform(put("/api/software/{id}", ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"categories\":[\"" + CATEGORY + "\"]}"))
                .andExpect(status().isNoContent());

        verify(updateHandler)
                .handle(new UpdateSoftwareCommand(
                        Actor.anonymous(),
                        new SoftwareId(ID),
                        new SoftwareTitle("Elite"),
                        null,
                        null,
                        VECTOR,
                        Set.of(),
                        Set.of(new CategoryId(CATEGORY))));
    }

    @Test
    void answers400ForAMalformedCategory() throws Exception {
        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"categories\":[\"games\"]}"))
                .andExpect(status().isBadRequest());
        verify(createHandler, never()).handle(any());
    }

    @Test
    void answers422ForACategoryNotInTheArchive() throws Exception {
        when(createHandler.handle(any(CreateSoftwareCommand.class))).thenThrow(new CategoryUnknownException());

        mvc.perform(post("/api/software")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Elite\",\"platform\":\"vector\",\"categories\":[\"" + CATEGORY + "\"]}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("category.unknown"))
                .andExpect(jsonPath("$.errors[0].field").value("categories"));
    }
}
