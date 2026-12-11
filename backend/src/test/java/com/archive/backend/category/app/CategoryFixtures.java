package com.archive.backend.category.app;

import static com.archive.backend.category.domain.CategoryTitleFixtures.titles;
import static com.archive.backend.journal.JournalTesting.NOW;

import com.archive.backend.category.domain.Category;
import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryParent;
import java.util.UUID;

/** The tree the category use case tests work on: Games → Action → Shooters, and Demoscene beside them. */
final class CategoryFixtures {

    static final CategoryId GAMES = id(1);
    static final CategoryId ACTION = id(2);
    static final CategoryId SHOOTERS = id(3);
    static final CategoryId DEMOSCENE = id(4);

    private CategoryFixtures() {}

    static CategoryId id(int n) {
        return new CategoryId(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n)));
    }

    static InMemoryCategoryRepository tree() {
        InMemoryCategoryRepository repository = new InMemoryCategoryRepository();
        repository.save(new Category(GAMES, titles("Games"), null, NOW));
        repository.save(new Category(ACTION, titles("Action"), CategoryParent.restore(ACTION, GAMES), NOW));
        repository.save(new Category(SHOOTERS, titles("Shooters"), CategoryParent.restore(SHOOTERS, ACTION), NOW));
        repository.save(new Category(DEMOSCENE, titles("Demoscene"), null, NOW));
        return repository;
    }
}
