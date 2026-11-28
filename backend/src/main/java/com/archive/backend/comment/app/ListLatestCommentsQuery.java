package com.archive.backend.comment.app;

import org.springframework.data.domain.Pageable;

/** Every comment of the archive, newest first, page by page. */
public record ListLatestCommentsQuery(Pageable pageable) {

    public static final int PAGE_SIZE = 20;
}
