package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.read.CategoryNode;
import com.archive.backend.publicapi.read.PublicCategoryReadRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicCategoryTreeHandler {

    private final PublicCategoryReadRepository reads;

    @Transactional(readOnly = true)
    public List<CategoryNode> handle(GetPublicCategoryTreeQuery q) {
        return reads.findTree();
    }
}
