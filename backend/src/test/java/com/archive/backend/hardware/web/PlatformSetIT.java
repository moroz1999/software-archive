package com.archive.backend.hardware.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The platforms are a fixed set of the code (docs/domain/hardware.md#platform): the set the contract names is exactly the
 * platforms the database holds, so a platform added to only one of them fails the build.
 */
@IntegrationTest
class PlatformSetIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void theSetOfPlatformsOfTheContractIsThePlatformsOfTheDatabase() throws Exception {
        List<String> stored = jdbc.queryForList("SELECT code FROM platform", String.class);

        assertThat(platformSet("/v3/api-docs/site")).containsExactlyInAnyOrderElementsOf(stored);
        assertThat(platformSet("/api/public/v1/openapi.json")).containsExactlyInAnyOrderElementsOf(stored);
    }

    @Test
    void everyCodeOfAPlatformRefersToTheSetOfPlatforms() throws Exception {
        JsonNode site = document("/v3/api-docs/site");
        assertThat(site.at("/components/schemas/PlatformDto/properties/code/$ref")
                        .asText())
                .isEqualTo("#/components/schemas/Platform");
        assertThat(site.at("/components/schemas/SoftwareRequestDto/properties/platform")
                        .toString())
                .contains("#/components/schemas/Platform");

        JsonNode published = document("/api/public/v1/openapi.json");
        assertThat(published
                        .at("/components/schemas/SoftwareItem/properties/platform/$ref")
                        .asText())
                .isEqualTo("#/components/schemas/Platform");
        assertThat(published
                        .at("/paths/~1api~1public~1v1~1software/get/parameters")
                        .toString())
                .contains("#/components/schemas/Platform");
    }

    private List<String> platformSet(String path) throws Exception {
        List<String> codes = new ArrayList<>();
        document(path).at("/components/schemas/Platform/enum").forEach(code -> codes.add(code.asText()));
        return codes;
    }

    private JsonNode document(String path) throws Exception {
        return json.readTree(mvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
    }
}
