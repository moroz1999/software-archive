package com.archive.backend.comment.domain;

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import java.util.UUID;

/**
 * The entry of the archive a discussion is about (docs/domain/comments.md): its kind and id, made only from the
 * typed id of that kind.
 */
@ValueObject
public record CommentTarget(CommentTargetType type, UUID id) {

    public static CommentTarget of(SoftwareId software) {
        return new CommentTarget(CommentTargetType.SOFTWARE, software.value());
    }

    public static CommentTarget of(ReleaseId release) {
        return new CommentTarget(CommentTargetType.RELEASE, release.value());
    }

    public static CommentTarget of(AuthorId author) {
        return new CommentTarget(CommentTargetType.AUTHOR, author.value());
    }

    public static CommentTarget of(GroupId group) {
        return new CommentTarget(CommentTargetType.GROUP, group.value());
    }

    public static CommentTarget of(LabelId label) {
        return new CommentTarget(CommentTargetType.LABEL, label.value());
    }

    /** What is answered when the entry is not in the archive. */
    public NotFoundException notFound() {
        return type.notFound();
    }
}
