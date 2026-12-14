package com.archive.backend.software.domain;

import static com.archive.backend.journal.JournalTesting.NOW;
import static com.archive.backend.software.domain.TestManuals.manual;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.MEMBER;
import static com.archive.backend.user.TestActors.MEMBER_ID;
import static com.archive.backend.user.TestActors.OTHER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.category.domain.CategorySet;
import com.archive.backend.hardware.domain.HardwareSet;
import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.user.domain.AddedBy;
import com.archive.backend.user.domain.ChangeForbiddenException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The manuals of software: files of its own, in an order, apart from its pictures (docs/domain/software.md#manuals). */
class SoftwareManualsTest {

    private static final SoftwareId ID = new SoftwareId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final HardwareSet NO_HARDWARE = HardwareSet.restore(Platform.VECTOR, Set.of());

    /** Software of the member with two manuals, and nothing changed since it was loaded. */
    private static Software software() {
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                NO_HARDWARE,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                new AddedBy(MEMBER_ID),
                NOW);
        software.addManuals(List.of(manual(1), manual(2)), MEMBER, NOW);
        software.pullEvents();
        return software;
    }

    @Test
    void addsManualsAfterThoseThereAre() {
        Software software = software();

        List<Manual> added = software.addManuals(List.of(manual(3)), MEMBER, NOW);

        assertThat(added).containsExactly(manual(3));
        assertThat(software.getManuals().all()).containsExactly(manual(1), manual(2), manual(3));
        assertThat(software.getScreenshots().all()).isEmpty();
    }

    @Test
    void putsTheManualsInTheOrderGivenWhenItNamesEveryOne() {
        Software software = software();

        software.reorderManuals(List.of(manual(2).id(), manual(1).id()), MEMBER, NOW);

        assertThat(software.getManuals().all()).containsExactly(manual(2), manual(1));
        assertThatThrownBy(() -> software.reorderManuals(List.of(manual(2).id()), MEMBER, NOW))
                .isInstanceOfSatisfying(
                        ManualOrderOutdatedException.class,
                        e -> assertThat(e.code()).isEqualTo("manual.order-outdated"));
        assertThatThrownBy(() -> software.reorderManuals(
                        List.of(manual(1).id(), manual(2).id(), manual(3).id()), MEMBER, NOW))
                .isInstanceOf(ManualOrderOutdatedException.class);
    }

    @Test
    void removesAManualAndDiscardsItsFile() {
        Software software = software();

        software.removeManual(manual(1).id(), MEMBER, NOW);

        assertThat(software.getManuals().all()).containsExactly(manual(2));
        assertThat(software.pullEvents())
                .contains(new ManualsDiscarded(List.of(manual(1).id())));
        assertThatThrownBy(() -> software.removeManual(manual(1).id(), MEMBER, NOW))
                .isInstanceOfSatisfying(
                        ManualNotFoundException.class, e -> assertThat(e.code()).isEqualTo("manual.not-found"));
    }

    @Test
    void manualsAreChangedByWhoeverMayChangeTheSoftware() {
        Software software = software();

        assertThatThrownBy(() -> software.addManuals(List.of(manual(3)), OTHER, NOW))
                .isInstanceOf(ChangeForbiddenException.class);
        assertThatThrownBy(() -> software.removeManual(manual(1).id(), OTHER, NOW))
                .isInstanceOf(ChangeForbiddenException.class);
        assertThatThrownBy(() -> software.reorderManuals(
                        List.of(manual(2).id(), manual(1).id()), OTHER, NOW))
                .isInstanceOf(ChangeForbiddenException.class);

        software.addManuals(List.of(manual(3)), ADMIN, NOW);
        assertThat(software.getManuals().all()).hasSize(3);
    }

    @Test
    void changingTheManualsChangesTheSoftware() {
        Software software = software();
        java.time.Instant later = NOW.plusSeconds(60);

        software.addManuals(List.of(manual(3)), MEMBER, later);

        assertThat(software.getModifiedAt()).isEqualTo(later);
    }

    @Test
    void deletingTheSoftwareDiscardsItsManuals() {
        Software software = software();

        software.delete();

        assertThat(software.pullEvents())
                .contains(new ManualsDiscarded(List.of(manual(1).id(), manual(2).id())));
    }
}
