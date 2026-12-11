package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.read.ListedAuthor;
import com.archive.backend.publicapi.read.PublicAuthorReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPublicLabelsHandler {

    private final PublicAuthorReadRepository reads;

    @Transactional(readOnly = true)
    public Page<ListedAuthor> handle(ListPublicLabelsQuery q) {
        return reads.findLabels(q.modifiedSince(), q.page().number(), q.page().size());
    }
}
