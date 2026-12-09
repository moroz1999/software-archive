package com.archive.backend.publicapi.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The OpenAPI document of the public API, which anybody downloads to build a client. It is kept in the repository, so
 * every change of the contract shows in review; run with {@code -Dopenapi.write=true} to write the current document.
 */
@IntegrationTest
class PublicApiContractIT {

    private static final Path KEPT = Path.of("public-api/openapi.json");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void anybodyDownloadsTheDocumentOfThePublicApiAsJson() throws Exception {
        JsonNode document = json.readTree(download("/api/public/v1/openapi.json"));

        assertThat(document.path("info").path("title").asText()).isNotBlank();
        assertThat(document.path("info").path("version").asText()).isEqualTo("1");
        assertThat(paths(document))
                .contains(
                        "/api/public/v1/software",
                        "/api/public/v1/software/{id}",
                        "/api/public/v1/releases",
                        "/api/public/v1/releases/{id}",
                        "/api/public/v1/people",
                        "/api/public/v1/people/{id}",
                        "/api/public/v1/groups",
                        "/api/public/v1/groups/{id}",
                        "/api/public/v1/labels",
                        "/api/public/v1/labels/{id}",
                        "/api/public/v1/categories",
                        "/api/public/v1/categories/{id}",
                        "/api/public/v1/events",
                        "/api/public/v1/events/{id}")
                .allMatch(path -> path.startsWith("/api/public/v1/"));
    }

    @Test
    void anybodyDownloadsTheDocumentOfThePublicApiAsYaml() throws Exception {
        String yaml = download("/api/public/v1/openapi.yaml");

        assertThat(yaml).startsWith("openapi:").contains("/api/public/v1/software/{id}:");
    }

    @Test
    void theDocumentOfTheSiteKeepsOutThePublicApi() throws Exception {
        assertThat(paths(json.readTree(download("/v3/api-docs/site"))))
                .noneMatch(path -> path.startsWith("/api/public/"));
    }

    @Test
    void everySchemaTheDocumentRefersToIsInIt() throws Exception {
        JsonNode document = json.readTree(download("/api/public/v1/openapi.json"));
        List<String> refs = new ArrayList<>();
        document.findValuesAsText("$ref").forEach(refs::add);

        assertThat(refs)
                .isNotEmpty()
                .allSatisfy(ref -> assertThat(document.at(ref.substring(1)).isMissingNode())
                        .as(ref)
                        .isFalse());
    }

    @Test
    void theKeptDocumentIsTheCurrentContract() throws Exception {
        String current = json.writerWithDefaultPrettyPrinter()
                        .writeValueAsString(json.readTree(download("/api/public/v1/openapi.json")))
                + "\n";
        if (Boolean.getBoolean("openapi.write")) {
            Files.createDirectories(KEPT.getParent());
            Files.writeString(KEPT, current, StandardCharsets.UTF_8);
        }

        assertThat(KEPT)
                .as("the kept document of the public API is stale: run `make api-types`")
                .exists();
        assertThat(Files.readString(KEPT, StandardCharsets.UTF_8))
                .as("the kept document of the public API is stale: run `make api-types`")
                .isEqualTo(current);
    }

    private String download(String path) throws Exception {
        return mvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private static List<String> paths(JsonNode document) {
        List<String> paths = new ArrayList<>();
        document.path("paths").fieldNames().forEachRemaining(paths::add);
        return paths;
    }
}
