package com.archive.backend.journal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Reads what the tests of the journal check: the journal as an administrator sees it, and the moment an entry was
 * last changed as the public API gives it (docs/domain/journal.md).
 */
public final class JournalReads {

    private JournalReads() {}

    /** The moment before an action, to the millisecond: the database keeps less than the clock gives. */
    public static Instant before() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    /** The latest actions first, as an administrator sees them: {@code $.content[0]} is the last one. */
    public static ResultActions journal(MockMvc mvc, AccessTokens tokens) throws Exception {
        return mvc.perform(get("/api/journal").with(TestActors.bearer(tokens, TestActors.ADMIN)))
                .andExpect(status().isOk());
    }

    /** The moment the public API says the entry at {@code path} was last changed. */
    public static Instant modifiedAt(MockMvc mvc, String path, Object... variables) throws Exception {
        String body = mvc.perform(get(path, variables))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return Instant.parse(JsonPath.read(body, "$.modifiedAt"));
    }

    /** Checks the entry at {@code path} was changed at or after {@code since}. */
    public static void assertModifiedSince(MockMvc mvc, Instant since, String path, Object... variables)
            throws Exception {
        assertThat(modifiedAt(mvc, path, variables)).isAfterOrEqualTo(since);
    }
}
