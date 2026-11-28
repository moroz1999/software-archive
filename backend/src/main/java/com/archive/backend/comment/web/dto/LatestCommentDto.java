package com.archive.backend.comment.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A comment of the whole archive with the entry it is about. */
public record LatestCommentDto(UUID id, String author, Instant postedAt, String text, TargetDto target) {

    /** The entry commented; a release also names its software, for the address of its page. */
    public record TargetDto(
            @Schema(ref = "CommentTargetType") String type,
            UUID id,
            String title,
            @Nullable UUID softwareId) {}
}
