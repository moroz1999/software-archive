package com.archive.backend.publicapi.app;

import com.archive.backend.category.domain.CategoryNotFoundException;
import com.archive.backend.publicapi.read.CategoryEntry;
import com.archive.backend.publicapi.read.PublicCategoryReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicCategoryHandler {

    private final PublicCategoryReadRepository reads;

    @Transactional(readOnly = true)
    public CategoryEntry handle(GetPublicCategoryQuery q) {
        return reads.findCategory(q.id().value()).orElseThrow(CategoryNotFoundException::new);
    }
}
