package com.archive.backend.category.app;

import com.archive.backend.category.domain.Category;
import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryNotFoundException;
import com.archive.backend.category.domain.CategoryParents;
import com.archive.backend.category.domain.CategoryRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateCategoryHandler {

    private final CategoryRepository repository;
    private final CategoryParents parents;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(UpdateCategoryCommand c) {
        Category.requireKeptBy(c.actor());
        Category category = repository.findById(c.id()).orElseThrow(CategoryNotFoundException::new);
        CategoryId parent = c.parent();
        Instant now = clock.instant();
        category.edit(c.titles(), parent == null ? null : parents.of(c.id(), parent), now);
        repository.save(category);
        journal.save(JournalEntry.of(c.actor(), now, JournalAction.CATEGORY_UPDATE, EntryRef.of(category.getId()), c));
        // The software of the category answers within this transaction (docs/backend.md).
        category.pullEvents().forEach(events::publishEvent);
    }
}
