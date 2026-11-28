package com.archive.backend.comment.infra;

import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.ADMIN_ID;
import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.OTHER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.user.TestActors;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserGroup;
import com.archive.backend.user.domain.UserId;
import com.archive.backend.user.domain.session.AccessTokens;
import com.jayway.jsonpath.JsonPath;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Discussions of the archive through the REST API, stored and read back (docs/features/comments.md). */
@IntegrationTest
@Transactional
@Rollback
class CommentsIT {

    private static final UUID ELITE = id(1);
    private static final UUID ELITE_AY = id(2);
    private static final UUID JANE = id(3);
    private static final UUID CREW = id(4);
    private static final UUID GHOST = id(5);
    private static final UUID SPECTRE = id(6);
    private static final UUID UNKNOWN = id(99);
    private static final Actor MODERATOR = new Actor(
            new UserId(UUID.fromString("00000000-0000-0000-00aa-000000000009")),
            Set.of(UserGroup.MODERATOR, UserGroup.MEMBER));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AccessTokens accessTokens;

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-00c0-%012d".formatted(n));
    }

    /** Elite with its release Elite AY, Jane Doe, the group Crew, and two labels of nobody: Ghost and Spectre. */
    @BeforeEach
    void insert() {
        TestActors.store(jdbc);
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by) VALUES (?, 'Elite', 'vector', ?)",
                ELITE,
                ADMIN_ID.value());
        jdbc.update(
                "INSERT INTO software_release (id, software_id, title, type, added_by) VALUES (?, ?, 'Elite AY', 'original', ?)",
                ELITE_AY,
                ELITE,
                ADMIN_ID.value());
        jdbc.update("INSERT INTO person (id, real_name) VALUES (?, 'Jane Doe')", JANE);
        jdbc.update("INSERT INTO \"group\" (id, name) VALUES (?, 'Crew')", CREW);
        jdbc.update("INSERT INTO label (id, name, is_display_name) VALUES (?, 'Ghost', false)", GHOST);
        jdbc.update("INSERT INTO label (id, name, is_display_name) VALUES (?, 'Spectre', false)", SPECTRE);
    }

    private ResultActions comment(Actor actor, String discussion, String text) throws Exception {
        return mvc.perform(post(discussion)
                .with(TestActors.bearer(accessTokens, actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"" + text + "\"}"));
    }

    /** Posts and answers with the id of the new comment. */
    private String posted(Actor actor, String discussion, String text) throws Exception {
        String body = comment(actor, discussion, text)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions thread(String discussion) throws Exception {
        return mvc.perform(get(discussion));
    }

    private ResultActions thread(String discussion, Actor actor) throws Exception {
        return mvc.perform(get(discussion).with(TestActors.bearer(accessTokens, actor)));
    }

    private ResultActions edit(Actor actor, String comment, String text) throws Exception {
        return mvc.perform(put("/api/comments/{id}", comment)
                .with(TestActors.bearer(accessTokens, actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"" + text + "\"}"));
    }

    private ResultActions remove(Actor actor, String comment) throws Exception {
        return mvc.perform(delete("/api/comments/{id}", comment).with(TestActors.bearer(accessTokens, actor)));
    }

    private void postedHoursAgo(String comment, int hours) {
        jdbc.update(
                "UPDATE comment SET posted_at = now() - make_interval(hours => ?) WHERE id = ?",
                hours,
                UUID.fromString(comment));
    }

    private int comments() {
        Integer count = jdbc.queryForObject("SELECT count(*) FROM comment", Integer.class);
        return count == null ? 0 : count;
    }

    @Test
    void aDiscussionIsATreeOfCommentsAndRepliesReadByEveryone() throws Exception {
        String first = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");
        String reply = posted(OTHER, "/api/comments/" + first + "/replies", "Agreed");
        posted(MEMBER, "/api/comments/" + reply + "/replies", "Thanks");
        posted(OTHER, "/api/software/" + ELITE + "/comments", "Hard though");

        thread("/api/software/" + ELITE + "/comments")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].author").value("TestMember"))
                .andExpect(jsonPath("$[0].text").value("Great game"))
                .andExpect(jsonPath("$[0].postedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].mayEdit").value(false))
                .andExpect(jsonPath("$[0].mayDelete").value(false))
                .andExpect(jsonPath("$[0].replies[0].id").value(reply))
                .andExpect(jsonPath("$[0].replies[0].author").value("TestOther"))
                .andExpect(jsonPath("$[0].replies[0].replies[0].text").value("Thanks"))
                .andExpect(jsonPath("$[1].text").value("Hard though"))
                .andExpect(jsonPath("$[1].replies").isEmpty());
    }

    @Test
    void tellsEachReaderWhatTheyMayDoToEachComment() throws Exception {
        posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");
        String old = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Old news");
        postedHoursAgo(old, 3);

        thread("/api/software/" + ELITE + "/comments", MEMBER)
                .andExpect(jsonPath("$[0].text").value("Old news"))
                .andExpect(jsonPath("$[0].mayEdit").value(false))
                .andExpect(jsonPath("$[0].mayDelete").value(false))
                .andExpect(jsonPath("$[1].mayEdit").value(true))
                .andExpect(jsonPath("$[1].mayDelete").value(true));
        thread("/api/software/" + ELITE + "/comments", OTHER)
                .andExpect(jsonPath("$[1].mayEdit").value(false))
                .andExpect(jsonPath("$[1].mayDelete").value(false));
        thread("/api/software/" + ELITE + "/comments", MODERATOR)
                .andExpect(jsonPath("$[0].mayEdit").value(false))
                .andExpect(jsonPath("$[0].mayDelete").value(true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"releases", "authors", "groups", "labels"})
    void everyKindOfEntryHasItsOwnDiscussion(String kind) throws Exception {
        UUID entry = switch (kind) {
            case "releases" -> ELITE_AY;
            case "authors" -> JANE;
            case "groups" -> CREW;
            default -> GHOST;
        };
        posted(MEMBER, "/api/%s/%s/comments".formatted(kind, entry), "Nice one");

        thread("/api/%s/%s/comments".formatted(kind, entry))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("Nice one"));
        thread("/api/software/" + ELITE + "/comments").andExpect(jsonPath("$").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"software", "releases", "authors", "groups", "labels"})
    void theDiscussionOfAnEntryNotInTheArchiveIsNotFound(String kind) throws Exception {
        thread("/api/%s/%s/comments".formatted(kind, UNKNOWN)).andExpect(status().isNotFound());
        comment(MEMBER, "/api/%s/%s/comments".formatted(kind, UNKNOWN), "Nice one")
                .andExpect(status().isNotFound());
    }

    @Test
    void aPublicVisitorCannotComment() throws Exception {
        mvc.perform(post("/api/software/{id}/comments", ELITE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Great game\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.required"));
        assertThat(comments()).isZero();
    }

    @Test
    void theAuthorEditsTheirCommentWithinTwoHoursAndThenItStands() throws Exception {
        String id = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");

        edit(MEMBER, id, "Great game, really").andExpect(status().isNoContent());
        thread("/api/software/" + ELITE + "/comments")
                .andExpect(jsonPath("$[0].text").value("Great game, really"));

        postedHoursAgo(id, 3);
        edit(MEMBER, id, "Changed")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("comment.edit-time-over"));
        thread("/api/software/" + ELITE + "/comments")
                .andExpect(jsonPath("$[0].text").value("Great game, really"));
    }

    @Test
    void nobodyElseEditsOrDeletesAComment() throws Exception {
        String id = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");

        edit(OTHER, id, "Changed")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("comment.not-yours"));
        remove(OTHER, id)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("comment.not-yours"));
        edit(MODERATOR, id, "Changed").andExpect(status().isForbidden());
        assertThat(comments()).isEqualTo(1);
    }

    @Test
    void deletingACommentDeletesTheRepliesUnderIt() throws Exception {
        String first = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");
        String reply = posted(OTHER, "/api/comments/" + first + "/replies", "Agreed");
        posted(MEMBER, "/api/comments/" + reply + "/replies", "Thanks");
        posted(OTHER, "/api/software/" + ELITE + "/comments", "Hard though");

        remove(MEMBER, first).andExpect(status().isNoContent());

        thread("/api/software/" + ELITE + "/comments")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("Hard though"));
        assertThat(comments()).isEqualTo(1);
    }

    @Test
    void theAuthorDeletesOnlyWithinTwoHoursAModeratorAtAnyTime() throws Exception {
        String id = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");
        postedHoursAgo(id, 3);

        remove(MEMBER, id)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("comment.edit-time-over"));
        remove(MODERATOR, id).andExpect(status().isNoContent());
        assertThat(comments()).isZero();

        String another = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Again");
        postedHoursAgo(another, 3);
        remove(ADMIN, another).andExpect(status().isNoContent());
        assertThat(comments()).isZero();
    }

    @Test
    void aChangeOfACommentNotInTheArchiveIsNotFound() throws Exception {
        edit(MEMBER, UNKNOWN.toString(), "Changed")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("comment.not-found"));
        remove(MEMBER, UNKNOWN.toString()).andExpect(status().isNotFound());
        comment(MEMBER, "/api/comments/" + UNKNOWN + "/replies", "Agreed")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("comment.not-found"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"software", "release", "author", "group", "label"})
    void deletingAnEntryDeletesItsDiscussion(String kind) throws Exception {
        String discussion = switch (kind) {
            case "software" -> "/api/software/" + ELITE + "/comments";
            case "release" -> "/api/releases/" + ELITE_AY + "/comments";
            case "author" -> "/api/authors/" + JANE + "/comments";
            case "group" -> "/api/groups/" + CREW + "/comments";
            default -> "/api/labels/" + GHOST + "/comments";
        };
        String address = switch (kind) {
            case "software" -> "/api/software/" + ELITE;
            case "release" -> "/api/software/" + ELITE + "/releases/" + ELITE_AY;
            case "author" -> "/api/authors/" + JANE;
            case "group" -> "/api/groups/" + CREW;
            default -> "/api/labels/" + GHOST;
        };
        String first = posted(MEMBER, discussion, "Nice one");
        posted(OTHER, "/api/comments/" + first + "/replies", "Agreed");

        mvc.perform(delete(address).with(TestActors.bearer(accessTokens, ADMIN)))
                .andExpect(status().isNoContent());

        assertThat(comments()).isZero();
    }

    @Test
    void aLabelMadeIntoAPersonHandsThePersonItsDiscussion() throws Exception {
        String first = posted(MEMBER, "/api/labels/" + GHOST + "/comments", "Who is this?");
        posted(OTHER, "/api/comments/" + first + "/replies", "A coder");

        String body = mvc.perform(post("/api/labels/{id}/author", GHOST).with(TestActors.bearer(accessTokens, ADMIN)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String person = JsonPath.read(body, "$.id");

        thread("/api/authors/" + person + "/comments")
                .andExpect(jsonPath("$[0].text").value("Who is this?"))
                .andExpect(jsonPath("$[0].replies[0].text").value("A coder"));
        assertThat(comments()).isEqualTo(2);
    }

    @Test
    void aLabelMergedIntoAGroupHandsItItsDiscussion() throws Exception {
        posted(MEMBER, "/api/groups/" + CREW + "/comments", "Great crew");
        posted(MEMBER, "/api/labels/" + GHOST + "/comments", "Who is this?");

        mvc.perform(post("/api/labels/{id}/merge-into-group", GHOST)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"group\": \"" + CREW + "\"}"))
                .andExpect(status().isNoContent());

        thread("/api/groups/" + CREW + "/comments")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("Great crew"))
                .andExpect(jsonPath("$[1].text").value("Who is this?"));
    }

    @Test
    void aLabelMergedIntoAnotherLabelHandsItItsDiscussion() throws Exception {
        posted(MEMBER, "/api/labels/" + SPECTRE + "/comments", "And this?");

        mvc.perform(post("/api/labels/{id}/merge-into-label", SPECTRE)
                        .with(TestActors.bearer(accessTokens, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"" + GHOST + "\"}"))
                .andExpect(status().isNoContent());

        thread("/api/labels/" + GHOST + "/comments")
                .andExpect(jsonPath("$[0].text").value("And this?"));
    }

    @Test
    void theLatestCommentsOfTheArchiveComeNewestFirstWithWhatTheyAreAbout() throws Exception {
        String onSoftware = posted(MEMBER, "/api/software/" + ELITE + "/comments", "Great game");
        postedHoursAgo(onSoftware, 5);
        String onRelease = posted(OTHER, "/api/releases/" + ELITE_AY + "/comments", "Great music");
        postedHoursAgo(onRelease, 4);
        String onAuthor = posted(MEMBER, "/api/authors/" + JANE + "/comments", "Great coder");
        postedHoursAgo(onAuthor, 3);
        String onGroup = posted(MEMBER, "/api/groups/" + CREW + "/comments", "Great crew");
        postedHoursAgo(onGroup, 2);
        String reply = posted(OTHER, "/api/comments/" + onSoftware + "/replies", "Agreed");
        postedHoursAgo(reply, 1);
        posted(MEMBER, "/api/labels/" + GHOST + "/comments", "Who is this?");

        mvc.perform(get("/api/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(6))
                .andExpect(jsonPath("$.content[0].text").value("Who is this?"))
                .andExpect(jsonPath("$.content[0].target.type").value("label"))
                .andExpect(jsonPath("$.content[0].target.id").value(GHOST.toString()))
                .andExpect(jsonPath("$.content[0].target.title").value("Ghost"))
                .andExpect(jsonPath("$.content[1].id").value(reply))
                .andExpect(jsonPath("$.content[1].author").value("TestOther"))
                .andExpect(jsonPath("$.content[1].target.type").value("software"))
                .andExpect(jsonPath("$.content[1].target.title").value("Elite"))
                .andExpect(jsonPath("$.content[1].target.softwareId").isEmpty())
                .andExpect(jsonPath("$.content[2].target.type").value("group"))
                .andExpect(jsonPath("$.content[2].target.title").value("Crew"))
                .andExpect(jsonPath("$.content[3].target.type").value("author"))
                .andExpect(jsonPath("$.content[3].target.title").value("Jane Doe"))
                .andExpect(jsonPath("$.content[4].target.type").value("release"))
                .andExpect(jsonPath("$.content[4].target.id").value(ELITE_AY.toString()))
                .andExpect(jsonPath("$.content[4].target.title").value("Elite AY"))
                .andExpect(jsonPath("$.content[4].target.softwareId").value(ELITE.toString()))
                .andExpect(jsonPath("$.content[5].id").value(onSoftware));
        mvc.perform(get("/api/comments").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].target.type").value("group"));
    }
}
