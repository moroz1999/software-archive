package com.archive.backend.comment.app;

import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.MEMBER_ID;
import static com.archive.backend.user.TestActors.OTHER;
import static com.archive.backend.user.TestActors.OTHER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentEditTimeOverException;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentNotFoundException;
import com.archive.backend.comment.domain.CommentNotYoursException;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.comment.domain.EditWindow;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.shared.domain.error.AuthenticationRequiredException;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Posting, replying, editing and deleting comments (docs/domain/comments.md). */
class CommentCommandsTest {

    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
    private static final EditWindow WINDOW = new EditWindow(Duration.ofHours(2));
    private static final CommentTarget ELITE =
            CommentTarget.of(new SoftwareId(UUID.fromString("00000000-0000-0000-0000-000000000001")));
    private static final CommentTarget CREW =
            CommentTarget.of(new GroupId(UUID.fromString("00000000-0000-0000-0000-000000000002")));

    private final InMemoryComments comments = new InMemoryComments();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final PostCommentHandler post = new PostCommentHandler(comments, comments, clock);
    private final ReplyToCommentHandler reply = new ReplyToCommentHandler(comments, clock);
    private final EditCommentHandler edit = new EditCommentHandler(comments, WINDOW, clock);
    private final DeleteCommentHandler delete = new DeleteCommentHandler(comments, WINDOW, clock);

    private CommentId stored(UserId author, Instant postedAt) {
        CommentId id = new CommentId(UUID.randomUUID());
        comments.save(Comment.restore(id, ELITE, null, author, new CommentText("Great game"), postedAt));
        return id;
    }

    @Test
    void postsACommentOnAnEntryByTheSignedInUserAtThisMoment() {
        comments.addEntry(ELITE);

        CommentId id = post.handle(new PostCommentCommand(MEMBER, ELITE, new CommentText("Great game")));

        Comment saved = comments.saved(id).orElseThrow();
        assertThat(saved.target()).isEqualTo(ELITE);
        assertThat(saved.parent()).isNull();
        assertThat(saved.author()).isEqualTo(MEMBER_ID);
        assertThat(saved.text()).isEqualTo(new CommentText("Great game"));
        assertThat(saved.postedAt()).isEqualTo(NOW);
    }

    @Test
    void asksAPublicVisitorToSignInBeforePosting() {
        comments.addEntry(ELITE);

        assertThatThrownBy(() ->
                        post.handle(new PostCommentCommand(Actor.anonymous(), ELITE, new CommentText("Great game"))))
                .isInstanceOf(AuthenticationRequiredException.class);
    }

    @Test
    void refusesACommentOnAnEntryNotInTheArchive() {
        assertThatThrownBy(() -> post.handle(new PostCommentCommand(MEMBER, ELITE, new CommentText("Great game"))))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("software.not-found"));
        assertThatThrownBy(() -> post.handle(new PostCommentCommand(MEMBER, CREW, new CommentText("Great crew"))))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("group.not-found"));
    }

    @Test
    void repliesUnderTheCommentInItsDiscussion() {
        CommentId parent = stored(MEMBER_ID, NOW.minus(Duration.ofDays(3)));

        CommentId id = reply.handle(new ReplyToCommentCommand(OTHER, parent, new CommentText("Agreed")));

        Comment saved = comments.saved(id).orElseThrow();
        assertThat(saved.parent()).isEqualTo(parent);
        assertThat(saved.target()).isEqualTo(ELITE);
        assertThat(saved.author()).isEqualTo(OTHER_ID);
        assertThat(saved.postedAt()).isEqualTo(NOW);
    }

    @Test
    void refusesAReplyToACommentThatDoesNotExist() {
        assertThatThrownBy(() -> reply.handle(
                        new ReplyToCommentCommand(MEMBER, new CommentId(UUID.randomUUID()), new CommentText("Agreed"))))
                .isInstanceOf(CommentNotFoundException.class);
    }

    @Test
    void asksAPublicVisitorToSignInBeforeReplying() {
        CommentId parent = stored(MEMBER_ID, NOW);

        assertThatThrownBy(() ->
                        reply.handle(new ReplyToCommentCommand(Actor.anonymous(), parent, new CommentText("Agreed"))))
                .isInstanceOf(AuthenticationRequiredException.class);
    }

    @Test
    void theAuthorEditsTheirFreshComment() {
        CommentId id = stored(MEMBER_ID, NOW.minus(Duration.ofMinutes(30)));

        edit.handle(new EditCommentCommand(MEMBER, id, new CommentText("Great game, really")));

        assertThat(comments.saved(id).map(Comment::text)).contains(new CommentText("Great game, really"));
    }

    @Test
    void refusesAnEditOfAnOldCommentOrOfAnotherUsersOne() {
        CommentId old = stored(MEMBER_ID, NOW.minus(Duration.ofHours(3)));
        CommentId fresh = stored(MEMBER_ID, NOW);

        assertThatThrownBy(() -> edit.handle(new EditCommentCommand(MEMBER, old, new CommentText("Changed"))))
                .isInstanceOf(CommentEditTimeOverException.class);
        assertThatThrownBy(() -> edit.handle(new EditCommentCommand(OTHER, fresh, new CommentText("Changed"))))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> edit.handle(
                        new EditCommentCommand(MEMBER, new CommentId(UUID.randomUUID()), new CommentText("Changed"))))
                .isInstanceOf(CommentNotFoundException.class);
        assertThat(comments.saved(old).map(Comment::text)).contains(new CommentText("Great game"));
    }

    @Test
    void theAuthorDeletesTheirFreshCommentWithItsReplies() {
        CommentId id = stored(MEMBER_ID, NOW.minus(Duration.ofMinutes(30)));
        CommentId answer = reply.handle(new ReplyToCommentCommand(OTHER, id, new CommentText("Agreed")));

        delete.handle(new DeleteCommentCommand(MEMBER, id));

        assertThat(comments.saved(id)).isEmpty();
        assertThat(comments.saved(answer)).isEmpty();
    }

    @Test
    void refusesToDeleteAnOldCommentOrAnotherUsersOne() {
        CommentId old = stored(MEMBER_ID, NOW.minus(Duration.ofHours(3)));
        CommentId fresh = stored(MEMBER_ID, NOW);

        assertThatThrownBy(() -> delete.handle(new DeleteCommentCommand(MEMBER, old)))
                .isInstanceOf(CommentEditTimeOverException.class);
        assertThatThrownBy(() -> delete.handle(new DeleteCommentCommand(OTHER, fresh)))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> delete.handle(new DeleteCommentCommand(MEMBER, new CommentId(UUID.randomUUID()))))
                .isInstanceOf(CommentNotFoundException.class);
        assertThat(comments.saved(old)).isPresent();
        assertThat(comments.saved(fresh)).isPresent();
    }
}
