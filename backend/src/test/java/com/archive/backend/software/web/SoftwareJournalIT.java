package com.archive.backend.software.web;

import static com.archive.backend.journal.JournalReads.assertModifiedSince;
import static com.archive.backend.journal.JournalReads.before;
import static com.archive.backend.journal.JournalReads.journal;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.software.domain.ScreenshotImages;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change of software, of its releases and of their pictures is written to the journal; a change of a release has
 * its software as target and moves the moment both were changed (docs/domain/journal.md).
 */
@IntegrationTest
@Transactional
@Rollback
class SoftwareJournalIT {

    private static final String RELEASE = """
            {"title": "Elite AY", "version": "1.1", "type": "mod", "releaseDate": null, "description": null,
             "hardware": [], "credits": []}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, @Nullable String json) throws Exception {
        request.with(TestActors.bearer(accessTokens, MEMBER));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String software(String title) {
        return """
                {"title": "%s", "platform": "vector", "hardware": [], "categories": [], "credits": []}""".formatted(title);
    }

    private String addSoftware() throws Exception {
        return idOf(send(post("/api/software"), software("Elite")).andExpect(status().isCreated()));
    }

    private String addRelease(String software) throws Exception {
        return idOf(send(post("/api/software/{id}/releases", software), RELEASE).andExpect(status().isCreated()));
    }

    private String addShot(String path, Object... variables) throws Exception {
        String body = mvc.perform(multipart(path, variables)
                        .file(new MockMultipartFile("files", "title.png", "image/png", ScreenshotImages.png()))
                        .with(TestActors.bearer(accessTokens, MEMBER)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$[0].id");
    }

    private ResultActions expectLast(
            String action, String subjectType, String subject, @Nullable String targetType, @Nullable String target)
            throws Exception {
        ResultActions last = journal(mvc, accessTokens)
                .andExpect(jsonPath("$.content[0].user").value("TestMember"))
                .andExpect(jsonPath("$.content[0].action").value(action))
                .andExpect(jsonPath("$.content[0].subject.type").value(subjectType))
                .andExpect(jsonPath("$.content[0].subject.id").value(subject))
                .andExpect(jsonPath("$.content[0].parameters.actor").doesNotExist());
        if (target == null) {
            last.andExpect(jsonPath("$.content[0].target").isEmpty());
        } else {
            last.andExpect(jsonPath("$.content[0].target.type").value(targetType))
                    .andExpect(jsonPath("$.content[0].target.id").value(target));
        }
        return last;
    }

    @Test
    void writesWhoAddedSoftwareAndWithWhat() throws Exception {
        String software = addSoftware();

        expectLast("software.create", "software", software, null, null)
                .andExpect(jsonPath("$.content[0].subject.title").value("Elite"))
                .andExpect(jsonPath("$.content[0].parameters.title").value("Elite"))
                .andExpect(jsonPath("$.content[0].parameters.platform").value("vector"));
    }

    @Test
    void writesEditedSoftwareAndMovesItsModificationMoment() throws Exception {
        String software = addSoftware();
        Instant before = before();

        send(put("/api/software/{id}", software), software("Elite Plus")).andExpect(status().isNoContent());

        expectLast("software.update", "software", software, null, null)
                .andExpect(jsonPath("$.content[0].parameters.title").value("Elite Plus"));
        assertModifiedSince(mvc, before, "/api/public/v1/software/{id}", software);
    }

    @Test
    void writesDeletedSoftware() throws Exception {
        String software = addSoftware();

        send(delete("/api/software/{id}", software), null).andExpect(status().isNoContent());

        expectLast("software.delete", "software", software, null, null);
    }

    @Test
    void writesAnAddedReleaseWithItsSoftwareAsTarget() throws Exception {
        String software = addSoftware();

        String release = addRelease(software);

        expectLast("release.create", "release", release, "software", software)
                .andExpect(jsonPath("$.content[0].parameters.content.title").value("Elite AY"));
    }

    @Test
    void writesAnEditedReleaseAndMovesTheModificationMomentOfItAndItsSoftware() throws Exception {
        String software = addSoftware();
        String release = addRelease(software);
        Instant before = before();

        send(put("/api/software/{id}/releases/{release}", software, release), RELEASE.replace("1.1", "1.2"))
                .andExpect(status().isNoContent());

        expectLast("release.update", "release", release, "software", software)
                .andExpect(jsonPath("$.content[0].parameters.content.version").value("1.2"));
        assertModifiedSince(mvc, before, "/api/public/v1/releases/{id}", release);
        assertModifiedSince(mvc, before, "/api/public/v1/software/{id}", software);
    }

    @Test
    void writesADeletedReleaseWithItsSoftwareAsTarget() throws Exception {
        String software = addSoftware();
        String release = addRelease(software);
        Instant before = before();

        send(delete("/api/software/{id}/releases/{release}", software, release), null)
                .andExpect(status().isNoContent());

        expectLast("release.delete", "release", release, "software", software);
        assertModifiedSince(mvc, before, "/api/public/v1/software/{id}", software);
    }

    @Test
    void writesAddedPicturesByTheirNamesAndSizesWithoutTheirContent() throws Exception {
        String software = addSoftware();
        Instant before = before();

        addShot("/api/software/{id}/screenshots", software);

        expectLast("pictures.add", "software", software, null, null)
                .andExpect(jsonPath("$.content[0].parameters.gallery").value("screenshots"))
                .andExpect(jsonPath("$.content[0].parameters.images[0].name").value("title.png"))
                .andExpect(jsonPath("$.content[0].parameters.images[0].size").value(ScreenshotImages.png().length))
                .andExpect(jsonPath("$.content[0].parameters.images[0].content").doesNotExist());
        assertModifiedSince(mvc, before, "/api/public/v1/software/{id}", software);
    }

    @Test
    void writesThePicturesOfAGalleryReorderedAndDeleted() throws Exception {
        String software = addSoftware();
        String first = addShot("/api/software/{id}/covers", software);
        String second = addShot("/api/software/{id}/covers", software);

        send(put("/api/software/{id}/covers/order", software), """
                        {"order": ["%s", "%s"]}""".formatted(second, first))
                .andExpect(status().isNoContent());
        expectLast("pictures.reorder", "software", software, null, null)
                .andExpect(jsonPath("$.content[0].parameters.gallery").value("covers"))
                .andExpect(jsonPath("$.content[0].parameters.order[0]").value(second));

        send(delete("/api/software/{id}/covers/{shot}", software, first), null).andExpect(status().isNoContent());
        expectLast("pictures.delete", "software", software, null, null)
                .andExpect(jsonPath("$.content[0].parameters.screenshotId").value(first));
    }

    @Test
    void writesTheScreenshotsOfAReleaseWithItsSoftwareAsTarget() throws Exception {
        String software = addSoftware();
        String release = addRelease(software);
        Instant before = before();

        String shot = addShot("/api/software/{id}/releases/{release}/screenshots", software, release);
        expectLast("pictures.add", "release", release, "software", software);
        assertModifiedSince(mvc, before, "/api/public/v1/releases/{id}", release);

        send(delete("/api/software/{id}/releases/{release}/screenshots/{shot}", software, release, shot), null)
                .andExpect(status().isNoContent());
        expectLast("pictures.delete", "release", release, "software", software);
    }
}
