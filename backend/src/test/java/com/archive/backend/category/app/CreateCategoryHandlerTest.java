package com.archive.backend.category.app;

import static com.archive.backend.category.app.CategoryFixtures.ACTION;
import static com.archive.backend.category.app.CategoryFixtures.id;
import static com.archive.backend.category.app.CategoryFixtures.tree;
import static com.archive.backend.category.domain.CategoryTitleFixtures.titles;
import static com.archive.backend.journal.JournalTesting.CLOCK;
import static com.archive.backend.journal.JournalTesting.NO_JOURNAL;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryParent;
import com.archive.backend.category.domain.CategoryParents;
import com.archive.backend.shared.domain.error.RuleViolationException;
import com.archive.backend.user.domain.ChangeForbiddenException;
import org.junit.jupiter.api.Test;

class CreateCategoryHandlerTest {

    private final InMemoryCategoryRepository repository = tree();
    private final CreateCategoryHandler handler =
            new CreateCategoryHandler(repository, new CategoryParents(repository), NO_JOURNAL, CLOCK);

    @Test
    void storesANewCategoryUnderItsParent() {
        CategoryId id = handler.handle(new CreateCategoryCommand(ADMIN, titles("Platformers"), ACTION));

        assertThat(repository.findById(id)).hasValueSatisfying(category -> {
            assertThat(category.getTitles()).isEqualTo(titles("Platformers"));
            assertThat(category.getParent()).isEqualTo(CategoryParent.restore(id, ACTION));
        });
    }

    @Test
    void storesANewCategoryAtTheTopWithoutAParent() {
        CategoryId id = handler.handle(new CreateCategoryCommand(ADMIN, titles("Series"), null));

        assertThat(repository.findById(id))
                .hasValueSatisfying(category -> assertThat(category.getParent()).isNull());
    }

    @Test
    void givesEveryCategoryItsOwnId() {
        CreateCategoryCommand command = new CreateCategoryCommand(ADMIN, titles("Misc"), null);

        assertThat(handler.handle(command)).isNotEqualTo(handler.handle(command));
    }

    @Test
    void refusesAParentOutsideTheArchiveAndStoresNothing() {
        int before = repository.count();

        assertThatThrownBy(() -> handler.handle(new CreateCategoryCommand(ADMIN, titles("Platformers"), id(9))))
                .isInstanceOfSatisfying(
                        RuleViolationException.class, e -> assertThat(e.code()).isEqualTo("category.parent-unknown"));
        assertThat(repository.count()).isEqualTo(before);
    }

    @Test
    void refusesAMember() {
        assertThatThrownBy(() -> handler.handle(new CreateCategoryCommand(MEMBER, titles("Platformers"), ACTION)))
                .isInstanceOf(ChangeForbiddenException.class);
    }
}
