package com.archive.backend.software.app;

import static com.archive.backend.journal.JournalTesting.CLOCK;
import static com.archive.backend.journal.JournalTesting.NOW;
import static com.archive.backend.journal.JournalTesting.NO_JOURNAL;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.BY_OTHER;
import static com.archive.backend.user.TestActors.MEMBER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.category.domain.CategorySet;
import com.archive.backend.hardware.domain.HardwareSet;
import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.shared.domain.error.RuleViolationException;
import com.archive.backend.software.domain.Software;
import com.archive.backend.software.domain.SoftwareCredits;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareTitle;
import com.archive.backend.user.domain.ChangeForbiddenException;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeleteSoftwareHandlerTest {

    private static final SoftwareId ID = new SoftwareId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final Platform VECTOR = Platform.VECTOR;

    private final InMemorySoftwareRepository repository = new InMemorySoftwareRepository();
    private final DeleteSoftwareHandler handler =
            new DeleteSoftwareHandler(repository, software -> false, event -> {}, NO_JOURNAL, CLOCK);

    @Test
    void removesTheSoftware() {
        repository.save(Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                HardwareSet.restore(VECTOR, Set.of()),
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW));

        handler.handle(new DeleteSoftwareCommand(ADMIN, ID));

        assertThat(repository.findById(ID)).isEmpty();
    }

    @Test
    void keepsSoftwareWithCompetitionResults() {
        repository.save(Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                HardwareSet.restore(VECTOR, Set.of()),
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW));
        DeleteSoftwareHandler withResults =
                new DeleteSoftwareHandler(repository, ID::equals, event -> {}, NO_JOURNAL, CLOCK);

        assertThatThrownBy(() -> withResults.handle(new DeleteSoftwareCommand(ADMIN, ID)))
                .isInstanceOfSatisfying(
                        RuleViolationException.class,
                        e -> assertThat(e.code()).isEqualTo("software.has-compo-entries"));
        assertThat(repository.findById(ID)).isPresent();
    }

    @Test
    void failsWhenTheSoftwareDoesNotExist() {
        assertThatThrownBy(() -> handler.handle(new DeleteSoftwareCommand(ADMIN, ID)))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("software.not-found"));
    }

    @Test
    void refusesSomeoneWhoMayNotChangeTheSoftwareAndKeepsIt() {
        repository.save(Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                HardwareSet.restore(VECTOR, Set.of()),
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW));

        assertThatThrownBy(() -> handler.handle(new DeleteSoftwareCommand(MEMBER, ID)))
                .isInstanceOf(ChangeForbiddenException.class);
        assertThat(repository.findById(ID)).isPresent();
    }
}
