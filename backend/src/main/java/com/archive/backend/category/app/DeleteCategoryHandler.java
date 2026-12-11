package com.archive.backend.category.app;

import com.archive.backend.category.domain.Category;
import com.archive.backend.category.domain.CategoryNotFoundException;
import com.archive.backend.category.domain.CategoryRepository;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteCategoryHandler {

    private final CategoryRepository repository;
    private final ApplicationEventPublisher events;
    private final JournalRepository journal;
    private final Clock clock;

    @Transactional
    public void handle(DeleteCategoryCommand c) {
        Category.requireKeptBy(c.actor());
        Category category = repository.findById(c.id()).orElseThrow(CategoryNotFoundException::new);
        category.delete();
        // Told before the deletion, while what the answers look up is still there (docs/backend.md).
        category.pullEvents().forEach(events::publishEvent);
        repository.delete(category);
        journal.save(JournalEntry.of(
                c.actor(), clock.instant(), JournalAction.CATEGORY_DELETE, EntryRef.of(category.getId()), c));
    }
}
