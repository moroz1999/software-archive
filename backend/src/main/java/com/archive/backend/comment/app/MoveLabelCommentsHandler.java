package com.archive.backend.comment.app;

import com.archive.backend.author.domain.LabelReplacedByAuthor;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentTransfers;
import com.archive.backend.group.domain.LabelReplacedByGroup;
import com.archive.backend.label.domain.LabelMergedIntoLabel;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * The discussion of a label replaced by a person, a group or another label becomes theirs, in the same transaction, so
 * nothing said about it is lost (docs/domain/comments.md).
 */
@Service
@RequiredArgsConstructor
public class MoveLabelCommentsHandler {

    private final CommentTransfers transfers;

    @EventListener
    public void on(LabelReplacedByAuthor replaced) {
        transfers.move(CommentTarget.of(replaced.label()), CommentTarget.of(replaced.author()));
    }

    @EventListener
    public void on(LabelReplacedByGroup replaced) {
        transfers.move(CommentTarget.of(replaced.label()), CommentTarget.of(replaced.group()));
    }

    @EventListener
    public void on(LabelMergedIntoLabel merged) {
        transfers.move(CommentTarget.of(merged.label()), CommentTarget.of(merged.into()));
    }
}
