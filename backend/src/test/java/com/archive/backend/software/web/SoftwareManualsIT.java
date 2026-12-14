package com.archive.backend.software.web;

import static com.archive.backend.journal.JournalReads.journal;
import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.OTHER;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.software.domain.ScreenshotImages;
import com.archive.backend.software.domain.TestManuals;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * The manuals of software through the API of the site: uploaded, listed, downloaded, ordered and deleted
 * (docs/features/manuals.md).
 */
@IntegrationTest
@Transactional
@Rollback
class SoftwareManualsIT {

    private static final String MANUALS = "/api/software/{softwareId}/manuals";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    private String elite;

    @BeforeEach
    void insert() throws Exception {
        TestActors.store(jdbc);
        String created = mvc.perform(post("/api/software")
                        .with(TestActors.bearer(accessTokens, MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Elite", "platform": "vector", "hardware": [], "categories": [], "credits": []}"""))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        elite = JsonPath.read(created, "$.id");
    }

    private static MockMultipartFile file(String name, byte[] bytes) {
        return new MockMultipartFile("files", name, "application/octet-stream", bytes);
    }

    private ResultActions upload(Actor actor, MockMultipartFile... files) throws Exception {
        var request = multipart(MANUALS, elite);
        for (MockMultipartFile file : files) {
            request.file(file);
        }
        return mvc.perform(request.with(TestActors.bearer(accessTokens, actor)));
    }

    private List<String> uploaded(MockMultipartFile... files) throws Exception {
        String body = upload(MEMBER, files)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$[*].id");
    }

    @Test
    void uploadsManualsAndListsThemInTheirOrderWithWhatIsKnownOfTheirFiles() throws Exception {
        upload(MEMBER, file("Elite — руководство.pdf", TestManuals.pdf()), file("readme.txt", TestManuals.text()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].fileName").value(contains("Elite — руководство.pdf", "readme.txt")));
        uploaded(
                file("maps.djvu", TestManuals.djvu()),
                file("MANUAL.DOC", TestManuals.doc()),
                file("manual.docx", TestManuals.zip()),
                file("tips.rtf", TestManuals.rtf()));
        uploaded(
                file("extras.zip", TestManuals.zip()),
                file("extras.rar", TestManuals.rar()),
                file("extras.7z", TestManuals.sevenZip()));

        mvc.perform(get(MANUALS, elite))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fileName")
                        .value(contains(
                                "Elite — руководство.pdf",
                                "readme.txt",
                                "maps.djvu",
                                "MANUAL.DOC",
                                "manual.docx",
                                "tips.rtf",
                                "extras.zip",
                                "extras.rar",
                                "extras.7z")))
                .andExpect(jsonPath("$[*].format")
                        .value(contains("pdf", "txt", "djvu", "doc", "docx", "rtf", "zip", "rar", "7z")))
                .andExpect(jsonPath("$[0].size").value(TestManuals.pdf().length))
                .andExpect(jsonPath("$[0].url").value(startsWith("/api/manuals/")));
    }

    @Test
    void givesAPdfAndATextToOpenAndAnyOtherManualToDownloadUnderItsOriginalName() throws Exception {
        List<String> ids = uploaded(
                file("Elite.pdf", TestManuals.pdf()),
                file("readme.txt", TestManuals.text()),
                file("Elite.djvu", TestManuals.djvu()));

        mvc.perform(get("/api/manuals/{id}", ids.get(0)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", startsWith("inline")))
                .andExpect(header().string("Content-Disposition", containsString("Elite.pdf")))
                .andExpect(content().bytes(TestManuals.pdf()));
        mvc.perform(get("/api/manuals/{id}", ids.get(1)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(header().string("Content-Disposition", startsWith("inline")))
                .andExpect(content().bytes(TestManuals.text()));
        mvc.perform(get("/api/manuals/{id}", ids.get(2)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("Elite.djvu")))
                .andExpect(content().bytes(TestManuals.djvu()));
    }

    @Test
    void refusesTheWholeUploadWhenOneFileIsNoManual() throws Exception {
        upload(MEMBER, file("Elite.pdf", TestManuals.pdf()), file("cover.png", ScreenshotImages.png()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("manual.format-unsupported"))
                .andExpect(jsonPath("$.errors[0].field").value("files"));

        mvc.perform(get(MANUALS, elite))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void putsTheManualsInANewOrderUnlessTheyChangedMeanwhile() throws Exception {
        List<String> ids = uploaded(file("one.pdf", TestManuals.pdf()), file("two.pdf", TestManuals.pdf()));

        mvc.perform(put(MANUALS + "/order", elite)
                        .with(TestActors.bearer(accessTokens, MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"order\": [\"%s\", \"%s\"]}".formatted(ids.get(1), ids.get(0))))
                .andExpect(status().isNoContent());
        mvc.perform(get(MANUALS, elite)).andExpect(jsonPath("$[*].fileName").value(contains("two.pdf", "one.pdf")));

        mvc.perform(put(MANUALS + "/order", elite)
                        .with(TestActors.bearer(accessTokens, MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"order\": [\"%s\"]}".formatted(ids.get(0))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("manual.order-outdated"));
    }

    @Test
    void deletesAManual() throws Exception {
        List<String> ids = uploaded(file("one.pdf", TestManuals.pdf()), file("two.pdf", TestManuals.pdf()));

        mvc.perform(delete(MANUALS + "/{manualId}", elite, ids.get(0)).with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isNoContent());

        mvc.perform(get(MANUALS, elite)).andExpect(jsonPath("$[*].id").value(contains(ids.get(1))));
        mvc.perform(delete(MANUALS + "/{manualId}", elite, ids.get(0)).with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("manual.not-found"));
        mvc.perform(get("/api/manuals/{id}", ids.get(0)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("manual.not-found"));
    }

    @Test
    void leavesTheManualsToWhoeverMayChangeTheSoftware() throws Exception {
        mvc.perform(multipart(MANUALS, elite).file(file("one.pdf", TestManuals.pdf())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.required"));
        upload(OTHER, file("one.pdf", TestManuals.pdf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("access.denied"));
        String id = uploaded(file("one.pdf", TestManuals.pdf())).getFirst();
        mvc.perform(delete(MANUALS + "/{manualId}", elite, id).with(TestActors.bearer(accessTokens, OTHER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void answersNotFoundForUnknownSoftware() throws Exception {
        UUID unknown = UUID.randomUUID();

        mvc.perform(get(MANUALS, unknown))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
        mvc.perform(multipart(MANUALS, unknown)
                        .file(file("one.pdf", TestManuals.pdf()))
                        .with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
        mvc.perform(get("/api/manuals/{id}", unknown))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("manual.not-found"));
    }

    @Test
    void writesEveryChangeOfTheManualsToTheJournalOfTheSoftware() throws Exception {
        List<String> ids = uploaded(file("one.pdf", TestManuals.pdf()), file("two.pdf", TestManuals.pdf()));
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("manuals.add"))
                .andExpect(jsonPath("$.content[0].subject.id").value(elite));

        mvc.perform(put(MANUALS + "/order", elite)
                .with(TestActors.bearer(accessTokens, MEMBER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"order\": [\"%s\", \"%s\"]}".formatted(ids.get(1), ids.get(0))));
        journal(mvc, accessTokens).andExpect(jsonPath("$.content[0].action").value("manuals.reorder"));

        mvc.perform(delete(MANUALS + "/{manualId}", elite, ids.get(0)).with(TestActors.bearer(accessTokens, MEMBER)));
        journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].action").value("manuals.delete"))
                .andExpect(jsonPath("$.content[0].subject.id").value(elite));
    }
}
