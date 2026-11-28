package com.archive.backend.comment.web.mapper;

import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.comment.read.CommentNode;
import com.archive.backend.comment.read.LatestComment;
import com.archive.backend.comment.web.dto.CommentDto;
import com.archive.backend.comment.web.dto.CommentRequestDto;
import com.archive.backend.comment.web.dto.LatestCommentDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CommentWebMapper {

    CommentDto toComment(CommentNode node);

    LatestCommentDto toLatest(LatestComment comment);

    /** The text sent; none is refused as too short. */
    default CommentText toText(CommentRequestDto request) {
        String text = request.text();
        return new CommentText(text == null ? "" : text);
    }
}
