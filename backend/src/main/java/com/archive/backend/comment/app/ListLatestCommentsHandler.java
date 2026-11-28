package com.archive.backend.comment.app;

import com.archive.backend.comment.read.CommentReadRepository;
import com.archive.backend.comment.read.LatestComment;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListLatestCommentsHandler {

    private final CommentReadRepository repository;

    @Transactional(readOnly = true)
    public Page<LatestComment> handle(ListLatestCommentsQuery q) {
        return repository.latest(q.pageable());
    }
}
