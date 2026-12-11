package com.archive.backend.category.app;

import com.archive.backend.category.domain.Category;
import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryParents;
import com.archive.backend.category.domain.CategoryRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateCategoryHandler {

    private final CategoryRepository repository;
    private final CategoryParents parents;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public CategoryId handle(CreateCategoryCommand c) {
        Category.requireKeptBy(c.actor());
        CategoryId id = new CategoryId(UUID.randomUUID());
        CategoryId parent = c.parent();
        Instant now = clock.instant();
        Category category = Category.create(id, c.titles(), parent == null ? null : parents.of(id, parent), now);
        repository.save(category);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.CATEGORY_CREATE, EntryRef.of(category.getId()), c));
        return category.getId();
    }
}
