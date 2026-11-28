package com.archive.backend.comment.web;

import static org.mockito.ArgumentMatchers.any;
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

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.comment.app.DeleteCommentCommand;
import com.archive.backend.comment.app.DeleteCommentHandler;
import com.archive.backend.comment.app.EditCommentCommand;
import com.archive.backend.comment.app.EditCommentHandler;
import com.archive.backend.comment.app.ListCommentsHandler;
import com.archive.backend.comment.app.ListCommentsQuery;
import com.archive.backend.comment.app.ListLatestCommentsHandler;
import com.archive.backend.comment.app.PostCommentCommand;
import com.archive.backend.comment.app.PostCommentHandler;
import com.archive.backend.comment.app.ReplyToCommentCommand;
import com.archive.backend.comment.app.ReplyToCommentHandler;
import com.archive.backend.comment.domain.CommentEditTimeOverException;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentNotFoundException;
import com.archive.backend.comment.domain.CommentNotYoursException;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.comment.read.CommentNode;
import com.archive.backend.comment.read.LatestComment;
import com.archive.backend.comment.web.mapper.CommentWebMapperImpl;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.shared.config.SecurityConfig;
import com.archive.backend.shared.config.WebConfig;
import com.archive.backend.shared.web.ApiExceptionHandler;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.SignInRequiredException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(CommentController.class)
@Import({SecurityConfig.class, WebConfig.class, CommentWebMapperImpl.class, ApiExceptionHandler.class})
class CommentControllerTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID COMMENT = UUID.fromString("00000000-0000-0000-00cc-000000000001");
    private static final UUID REPLY = UUID.fromString("00000000-0000-0000-00cc-000000000002");
    private static final CommentTarget ELITE = CommentTarget.of(new SoftwareId(ID));
    private static final Instant POSTED = Instant.parse("2026-11-28T10:00:00Z");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ListCommentsHandler listHandler;

    @MockitoBean
    private ListLatestCommentsHandler latestHandler;

    @MockitoBean
    private PostCommentHandler postHandler;

    @MockitoBean
    private ReplyToCommentHandler replyHandler;

    @MockitoBean
    private EditCommentHandler editHandler;

    @MockitoBean
    private DeleteCommentHandler deleteHandler;

    /** The address of the discussion of every kind of entry, and the entry it names. */
    static Stream<Arguments> discussions() {
        return Stream.of(
                Arguments.of("software", (Function<UUID, CommentTarget>) id -> CommentTarget.of(new SoftwareId(id))),
                Arguments.of("releases", (Function<UUID, CommentTarget>) id -> CommentTarget.of(new ReleaseId(id))),
                Arguments.of("authors", (Function<UUID, CommentTarget>) id -> CommentTarget.of(new AuthorId(id))),
                Arguments.of("groups", (Function<UUID, CommentTarget>) id -> CommentTarget.of(new GroupId(id))),
                Arguments.of("labels", (Function<UUID, CommentTarget>) id -> CommentTarget.of(new LabelId(id))));
    }

    private ResultActions send(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String body)
            throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void returnsTheDiscussionAsATreeWithWhatTheReaderMayDo() throws Exception {
        CommentNode reply = new CommentNode(REPLY, "Zed", POSTED.plusSeconds(60), "Agreed", true, true, List.of());
        when(listHandler.handle(new ListCommentsQuery(Actor.anonymous(), ELITE)))
                .thenReturn(
                        List.of(new CommentNode(COMMENT, "Zork", POSTED, "Great game", false, false, List.of(reply))));

        mvc.perform(get("/api/software/{id}/comments", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(COMMENT.toString()))
                .andExpect(jsonPath("$[0].author").value("Zork"))
                .andExpect(jsonPath("$[0].postedAt").value("2026-11-28T10:00:00Z"))
                .andExpect(jsonPath("$[0].text").value("Great game"))
                .andExpect(jsonPath("$[0].mayEdit").value(false))
                .andExpect(jsonPath("$[0].mayDelete").value(false))
                .andExpect(jsonPath("$[0].replies[0].id").value(REPLY.toString()))
                .andExpect(jsonPath("$[0].replies[0].mayEdit").value(true))
                .andExpect(jsonPath("$[0].replies[0].replies").isEmpty());
    }

    @ParameterizedTest
    @MethodSource("discussions")
    void readsTheDiscussionOfEveryKindOfEntry(String path, Function<UUID, CommentTarget> target) throws Exception {
        when(listHandler.handle(new ListCommentsQuery(Actor.anonymous(), target.apply(ID))))
                .thenReturn(List.of(new CommentNode(COMMENT, "Zork", POSTED, "Great", false, false, List.of())));

        mvc.perform(get("/api/{path}/{id}/comments", path, ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(COMMENT.toString()));
    }

    @ParameterizedTest
    @MethodSource("discussions")
    void postsOnEveryKindOfEntry(String path, Function<UUID, CommentTarget> target) throws Exception {
        when(postHandler.handle(new PostCommentCommand(Actor.anonymous(), target.apply(ID), new CommentText("Great"))))
                .thenReturn(new CommentId(COMMENT));

        send(post("/api/{path}/{id}/comments", path, ID), "{\"text\": \"Great\"}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/comments/" + COMMENT))
                .andExpect(jsonPath("$.id").value(COMMENT.toString()));
    }

    @Test
    void answers404ForTheDiscussionOfAnUnknownEntry() throws Exception {
        when(listHandler.handle(any())).thenThrow(new SoftwareNotFoundException());
        when(postHandler.handle(any())).thenThrow(new SoftwareNotFoundException());

        mvc.perform(get("/api/software/{id}/comments", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
        send(post("/api/software/{id}/comments", ID), "{\"text\": \"Great\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("software.not-found"));
    }

    @Test
    void answers401ToAPublicVisitorPosting() throws Exception {
        when(postHandler.handle(any())).thenThrow(new SignInRequiredException());

        send(post("/api/software/{id}/comments", ID), "{\"text\": \"Great\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.required"));
    }

    @Test
    void answers400ForATextTooShortOrMissing() throws Exception {
        send(post("/api/software/{id}/comments", ID), "{\"text\": \" a \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("comment.text-invalid"));
        send(post("/api/software/{id}/comments", ID), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("comment.text-invalid"));
        send(post("/api/comments/{id}/replies", COMMENT), "{\"text\": \"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("comment.text-invalid"));
        send(put("/api/comments/{id}", COMMENT), "{\"text\": \"" + "a".repeat(5001) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("comment.text-invalid"));
        verify(postHandler, never()).handle(any());
        verify(replyHandler, never()).handle(any());
        verify(editHandler, never()).handle(any());
    }

    @Test
    void repliesToAComment() throws Exception {
        when(replyHandler.handle(new ReplyToCommentCommand(
                        Actor.anonymous(), new CommentId(COMMENT), new CommentText("Agreed"))))
                .thenReturn(new CommentId(REPLY));

        send(post("/api/comments/{id}/replies", COMMENT), "{\"text\": \"Agreed\"}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/comments/" + REPLY))
                .andExpect(jsonPath("$.id").value(REPLY.toString()));
    }

    @Test
    void answers404ForAReplyToAnUnknownComment() throws Exception {
        when(replyHandler.handle(any())).thenThrow(new CommentNotFoundException());

        send(post("/api/comments/{id}/replies", COMMENT), "{\"text\": \"Agreed\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("comment.not-found"));
    }

    @Test
    void editsAComment() throws Exception {
        send(put("/api/comments/{id}", COMMENT), "{\"text\": \"Great game, really\"}")
                .andExpect(status().isNoContent());

        verify(editHandler)
                .handle(new EditCommentCommand(
                        Actor.anonymous(), new CommentId(COMMENT), new CommentText("Great game, really")));
    }

    @Test
    void deletesAComment() throws Exception {
        mvc.perform(delete("/api/comments/{id}", COMMENT)).andExpect(status().isNoContent());

        verify(deleteHandler).handle(new DeleteCommentCommand(Actor.anonymous(), new CommentId(COMMENT)));
    }

    @Test
    void answers403ForAChangeOfAnotherUsersComment() throws Exception {
        org.mockito.Mockito.doThrow(new CommentNotYoursException())
                .when(editHandler)
                .handle(any());
        org.mockito.Mockito.doThrow(new CommentNotYoursException())
                .when(deleteHandler)
                .handle(any());

        send(put("/api/comments/{id}", COMMENT), "{\"text\": \"Changed\"}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("comment.not-yours"));
        mvc.perform(delete("/api/comments/{id}", COMMENT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("comment.not-yours"));
    }

    @Test
    void answers422OnceTheTimeToChangeTheCommentIsOver() throws Exception {
        org.mockito.Mockito.doThrow(new CommentEditTimeOverException())
                .when(editHandler)
                .handle(any());
        org.mockito.Mockito.doThrow(new CommentEditTimeOverException())
                .when(deleteHandler)
                .handle(any());

        send(put("/api/comments/{id}", COMMENT), "{\"text\": \"Changed\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("comment.edit-time-over"));
        mvc.perform(delete("/api/comments/{id}", COMMENT))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("comment.edit-time-over"));
    }

    @Test
    void answers404ForAChangeOfAnUnknownComment() throws Exception {
        org.mockito.Mockito.doThrow(new CommentNotFoundException())
                .when(editHandler)
                .handle(any());
        org.mockito.Mockito.doThrow(new CommentNotFoundException())
                .when(deleteHandler)
                .handle(any());

        send(put("/api/comments/{id}", COMMENT), "{\"text\": \"Changed\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("comment.not-found"));
        mvc.perform(delete("/api/comments/{id}", COMMENT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("comment.not-found"));
    }

    @Test
    void listsTheLatestCommentsOfTheArchiveWithWhatTheyAreAbout() throws Exception {
        UUID release = UUID.fromString("00000000-0000-0000-0000-000000000002");
        when(latestHandler.handle(any()))
                .thenReturn(new PageImpl<>(
                        List.of(new LatestComment(
                                COMMENT,
                                "Zork",
                                POSTED,
                                "Great release",
                                new LatestComment.Target("release", release, "Elite AY", ID))),
                        PageRequest.of(1, 20),
                        21));

        mvc.perform(get("/api/comments").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(COMMENT.toString()))
                .andExpect(jsonPath("$.content[0].author").value("Zork"))
                .andExpect(jsonPath("$.content[0].postedAt").value("2026-11-28T10:00:00Z"))
                .andExpect(jsonPath("$.content[0].text").value("Great release"))
                .andExpect(jsonPath("$.content[0].target.type").value("release"))
                .andExpect(jsonPath("$.content[0].target.id").value(release.toString()))
                .andExpect(jsonPath("$.content[0].target.title").value("Elite AY"))
                .andExpect(jsonPath("$.content[0].target.softwareId").value(ID.toString()))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(21));
    }
}
