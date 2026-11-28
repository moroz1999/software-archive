package com.archive.backend.comment.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The settings of comments (docs/features/comments.md). */
@ConfigurationProperties("comments")
public record CommentsProperties(Duration editWindow) {}
