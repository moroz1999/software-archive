package com.archive.backend.publicapi.web;

import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.publicapi.app.GetPublicCategoryHandler;
import com.archive.backend.publicapi.app.GetPublicCategoryQuery;
import com.archive.backend.publicapi.app.GetPublicCategoryTreeHandler;
import com.archive.backend.publicapi.app.GetPublicCategoryTreeQuery;
import com.archive.backend.publicapi.web.dto.PublicCategoryDto;
import com.archive.backend.publicapi.web.dto.PublicCategoryNodeDto;
import com.archive.backend.publicapi.web.mapper.PublicWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The tree of categories for any outside reader (docs/features/public-api.md). */
@RestController
@RequestMapping(PublicApi.ROOT + "/categories")
@RequiredArgsConstructor
public class PublicCategoryController {

    private final GetPublicCategoryTreeHandler getTree;
    private final GetPublicCategoryHandler getCategory;
    private final PublicWebMapper mapper;

    @Operation(summary = "The whole tree of categories, in its order")
    @GetMapping
    public List<PublicCategoryNodeDto> getTree() {
        return mapper.toCategoryTree(getTree.handle(new GetPublicCategoryTreeQuery()));
    }

    @Operation(summary = "One category")
    @GetMapping("/{id}")
    public PublicCategoryDto getCategory(@PathVariable UUID id) {
        return mapper.toCategory(getCategory.handle(new GetPublicCategoryQuery(new CategoryId(id))));
    }
}
