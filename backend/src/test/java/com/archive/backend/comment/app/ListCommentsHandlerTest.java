package com.archive.backend.comment.app;

import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.OTHER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.EditWindow;
import com.archive.backend.comment.read.CommentNode;
import com.archive.backend.comment.read.CommentReadRepository;
import com.archive.backend.comment.read.CommentRow;
import com.archive.backend.comment.read.LatestComment;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.user.domain.Actor;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** The discussion of an entry as a tree, with what the reader may do (docs/domain/comments.md). */
class ListCommentsHandlerTest {

    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
    private static final UUID RELEASE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final CommentTarget RELEASE = CommentTarget.of(new ReleaseId(RELEASE_ID));

    private final List<CommentRow> rows = new ArrayList<>();
    private boolean exists = true;
    private final ListCommentsHandler handler = new ListCommentsHandler(
            new CommentReadRepository() {
                @Override
                public boolean targetExists(String type, UUID id) {
                    return exists && type.equals("release") && id.equals(RELEASE_ID);
                }

                @Override
                public List<CommentRow> thread(String type, UUID id) {
                    return rows;
                }

                @Override
                public Page<LatestComment> latest(Pageable pageable) {
                    throw new UnsupportedOperationException();
                }
            },
            new EditWindow(Duration.ofHours(2)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-00cc-%012d".formatted(n));
    }

    private void row(int n, @Nullable Integer parent, Actor author, String name, Duration ago) {
        rows.add(new CommentRow(
                id(n),
                parent == null ? null : id(parent),
                author.signedIn().value(),
                name,
                NOW.minus(ago),
                "Comment " + n));
    }

    @Test
    void buildsTheTreeOfRepliesInTheOrderTheyWerePosted() {
        row(1, null, MEMBER, "TestMember", Duration.ofDays(2));
        row(2, 1, other(), "TestOther", Duration.ofDays(1));
        row(3, null, other(), "TestOther", Duration.ofHours(5));
        row(4, 2, MEMBER, "TestMember", Duration.ofHours(4));
        row(5, 1, MEMBER, "TestMember", Duration.ofHours(3));

        List<CommentNode> tree = handler.handle(new ListCommentsQuery(Actor.anonymous(), RELEASE));

        assertThat(tree).extracting(CommentNode::id).containsExactly(id(1), id(3));
        assertThat(tree.getFirst().replies()).extracting(CommentNode::id).containsExactly(id(2), id(5));
        assertThat(tree.getFirst().replies().getFirst().replies())
                .extracting(CommentNode::id)
                .containsExactly(id(4));
        assertThat(tree.getFirst().author()).isEqualTo("TestMember");
        assertThat(tree.getFirst().text()).isEqualTo("Comment 1");
        assertThat(tree.getFirst().postedAt()).isEqualTo(NOW.minus(Duration.ofDays(2)));
    }

    @Test
    void tellsTheAuthorTheyMayChangeOnlyTheirFreshComments() {
        row(1, null, MEMBER, "TestMember", Duration.ofHours(3));
        row(2, null, MEMBER, "TestMember", Duration.ofMinutes(10));
        row(3, null, other(), "TestOther", Duration.ofMinutes(10));

        List<CommentNode> tree = handler.handle(new ListCommentsQuery(MEMBER, RELEASE));

        assertThat(tree).extracting(CommentNode::mayEdit).containsExactly(false, true, false);
        assertThat(tree).extracting(CommentNode::mayDelete).containsExactly(false, true, false);
    }

    @Test
    void tellsAPublicVisitorTheyMayChangeNothing() {
        row(1, null, MEMBER, "TestMember", Duration.ofMinutes(10));

        List<CommentNode> tree = handler.handle(new ListCommentsQuery(Actor.anonymous(), RELEASE));

        assertThat(tree.getFirst().mayEdit()).isFalse();
        assertThat(tree.getFirst().mayDelete()).isFalse();
    }

    @Test
    void failsForAnEntryNotInTheArchive() {
        exists = false;

        assertThatThrownBy(() -> handler.handle(new ListCommentsQuery(MEMBER, RELEASE)))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("release.not-found"));
    }

    private static Actor other() {
        return OTHER;
    }
}
