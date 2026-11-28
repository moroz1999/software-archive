package com.archive.backend.comment.domain;

import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.MEMBER_ID;
import static com.archive.backend.user.TestActors.OTHER;
import static com.archive.backend.user.TestActors.OTHER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.shared.domain.error.AuthenticationRequiredException;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserGroup;
import com.archive.backend.user.domain.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CommentTest {

    private static final Instant POSTED = Instant.parse("2026-11-28T10:00:00Z");
    private static final Instant SOON = POSTED.plus(Duration.ofMinutes(119));
    private static final Instant LATE = POSTED.plus(Duration.ofHours(2));
    private static final EditWindow WINDOW = new EditWindow(Duration.ofHours(2));
    private static final CommentTarget ELITE =
            CommentTarget.of(new SoftwareId(UUID.fromString("00000000-0000-0000-0000-000000000001")));
    private static final Actor MODERATOR = new Actor(
            new UserId(UUID.fromString("00000000-0000-0000-00aa-000000000009")),
            Set.of(UserGroup.MODERATOR, UserGroup.MEMBER));

    private static CommentId id(int n) {
        return new CommentId(UUID.fromString("00000000-0000-0000-00cc-%012d".formatted(n)));
    }

    private static Comment byMember() {
        return Comment.post(id(1), ELITE, MEMBER_ID, new CommentText("Great game"), POSTED);
    }

    @Test
    void aPostedCommentStartsADiscussionOfItsEntry() {
        Comment comment = byMember();

        assertThat(comment.id()).isEqualTo(id(1));
        assertThat(comment.target()).isEqualTo(ELITE);
        assertThat(comment.parent()).isNull();
        assertThat(comment.author()).isEqualTo(MEMBER_ID);
        assertThat(comment.text()).isEqualTo(new CommentText("Great game"));
        assertThat(comment.postedAt()).isEqualTo(POSTED);
    }

    @Test
    void aReplyBelongsToTheSameDiscussionUnderTheCommentItAnswers() {
        Comment reply = byMember().reply(id(2), OTHER_ID, new CommentText("Agreed"), SOON);

        assertThat(reply.id()).isEqualTo(id(2));
        assertThat(reply.target()).isEqualTo(ELITE);
        assertThat(reply.parent()).isEqualTo(id(1));
        assertThat(reply.author()).isEqualTo(OTHER_ID);
        assertThat(reply.postedAt()).isEqualTo(SOON);
    }

    @Test
    void theAuthorEditsTheirCommentWithinTwoHours() {
        Comment comment = byMember();

        comment.edit(MEMBER, new CommentText("Great game, really"), SOON, WINDOW);

        assertThat(comment.text()).isEqualTo(new CommentText("Great game, really"));
        assertThat(comment.postedAt()).isEqualTo(POSTED);
    }

    @Test
    void theTextStandsOnceTwoHoursHavePassed() {
        Comment comment = byMember();

        assertThatThrownBy(() -> comment.edit(MEMBER, new CommentText("Changed"), LATE, WINDOW))
                .isInstanceOfSatisfying(
                        CommentEditTimeOverException.class,
                        e -> assertThat(e.code()).isEqualTo("comment.edit-time-over"));
        assertThat(comment.text()).isEqualTo(new CommentText("Great game"));
    }

    @Test
    void nobodyButTheAuthorEditsAComment() {
        Comment comment = byMember();

        assertThatThrownBy(() -> comment.edit(OTHER, new CommentText("Changed"), SOON, WINDOW))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> comment.edit(MODERATOR, new CommentText("Changed"), SOON, WINDOW))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> comment.edit(ADMIN, new CommentText("Changed"), SOON, WINDOW))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> comment.edit(Actor.anonymous(), new CommentText("Changed"), SOON, WINDOW))
                .isInstanceOf(AuthenticationRequiredException.class);
        assertThat(comment.text()).isEqualTo(new CommentText("Great game"));
    }

    @Test
    void theAuthorDeletesTheirCommentOnlyWithinTwoHours() {
        Comment comment = byMember();

        assertThatCode(() -> comment.requireDeletableBy(MEMBER, SOON, WINDOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> comment.requireDeletableBy(MEMBER, LATE, WINDOW))
                .isInstanceOf(CommentEditTimeOverException.class);
    }

    @Test
    void moderatorsAndAdministratorsDeleteAnyCommentAtAnyTime() {
        Comment comment = byMember();

        assertThatCode(() -> comment.requireDeletableBy(MODERATOR, LATE, WINDOW))
                .doesNotThrowAnyException();
        assertThatCode(() -> comment.requireDeletableBy(ADMIN, LATE, WINDOW)).doesNotThrowAnyException();
    }

    @Test
    void anotherMemberDeletesNoComment() {
        Comment comment = byMember();

        assertThatThrownBy(() -> comment.requireDeletableBy(OTHER, SOON, WINDOW))
                .isInstanceOf(CommentNotYoursException.class);
        assertThatThrownBy(() -> comment.requireDeletableBy(Actor.anonymous(), SOON, WINDOW))
                .isInstanceOf(AuthenticationRequiredException.class);
    }

    @Test
    void theWindowTellsTheReaderWhatTheyMayDo() {
        assertThat(WINDOW.mayEdit(MEMBER, MEMBER_ID, POSTED, SOON)).isTrue();
        assertThat(WINDOW.mayEdit(MEMBER, MEMBER_ID, POSTED, LATE)).isFalse();
        assertThat(WINDOW.mayEdit(OTHER, MEMBER_ID, POSTED, SOON)).isFalse();
        assertThat(WINDOW.mayEdit(MODERATOR, MEMBER_ID, POSTED, SOON)).isFalse();
        assertThat(WINDOW.mayEdit(Actor.anonymous(), MEMBER_ID, POSTED, SOON)).isFalse();

        assertThat(WINDOW.mayDelete(MEMBER, MEMBER_ID, POSTED, SOON)).isTrue();
        assertThat(WINDOW.mayDelete(MEMBER, MEMBER_ID, POSTED, LATE)).isFalse();
        assertThat(WINDOW.mayDelete(OTHER, MEMBER_ID, POSTED, SOON)).isFalse();
        assertThat(WINDOW.mayDelete(MODERATOR, MEMBER_ID, POSTED, LATE)).isTrue();
        assertThat(WINDOW.mayDelete(ADMIN, MEMBER_ID, POSTED, LATE)).isTrue();
        assertThat(WINDOW.mayDelete(Actor.anonymous(), MEMBER_ID, POSTED, SOON)).isFalse();
    }
}
