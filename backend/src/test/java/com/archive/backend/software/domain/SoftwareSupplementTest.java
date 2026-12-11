package com.archive.backend.software.domain;

import static com.archive.backend.journal.JournalTesting.NOW;
import static com.archive.backend.user.TestActors.BY_OTHER;
import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryLine;
import com.archive.backend.category.domain.CategorySet;
import com.archive.backend.hardware.domain.HardwareSet;
import com.archive.backend.hardware.domain.Platform;
import java.time.Year;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** An import adds what the software lacks and never rewrites what it has (docs/domain/imports.md). */
class SoftwareSupplementTest {

    private static final HardwareSet NO_HARDWARE = HardwareSet.restore(Platform.VECTOR, Set.of());
    private static final SoftwareReference IVAN = reference(1);
    private static final SoftwareReference ZORK = reference(2);
    private static final CategorySet GAMES = CategorySet.restore(List.of(new CategoryLine(category(11), List.of())));
    private static final CategorySet GAMES_AND_DEMOS = CategorySet.restore(
            List.of(new CategoryLine(category(11), List.of()), new CategoryLine(category(12), List.of())));

    @Test
    void fillsTheDescriptionAndTheDateOnlyWhileTheyAreEmpty() {
        Software described = software(new SoftwareDescription("Ours"), ReleaseDate.ofYear(Year.of(1987)));
        Software empty = software(null, null);

        described.supplement(
                new SoftwareDescription("Theirs"),
                ReleaseDate.ofYear(Year.of(1990)),
                PreservationStatus.UNKNOWN,
                GAMES,
                SoftwareCredits.EMPTY,
                NOW);
        empty.supplement(
                new SoftwareDescription("Theirs"),
                ReleaseDate.ofYear(Year.of(1990)),
                PreservationStatus.UNKNOWN,
                GAMES,
                SoftwareCredits.EMPTY,
                NOW);

        assertThat(described.getDescription()).isEqualTo(new SoftwareDescription("Ours"));
        assertThat(described.getReleaseDate()).isEqualTo(ReleaseDate.ofYear(Year.of(1987)));
        assertThat(empty.getDescription()).isEqualTo(new SoftwareDescription("Theirs"));
        assertThat(empty.getReleaseDate()).isEqualTo(ReleaseDate.ofYear(Year.of(1990)));
    }

    @Test
    void fillsThePreservationStatusOnlyWhileItIsUnknown() {
        Software unknown = software(null, null);
        Software known = software(null, null);
        known.changePreservation(PreservationStatus.IN_SALES, NOW);

        unknown.supplement(null, null, PreservationStatus.MISSING_IN_ACTION, GAMES, SoftwareCredits.EMPTY, NOW);
        known.supplement(null, null, PreservationStatus.MISSING_IN_ACTION, GAMES, SoftwareCredits.EMPTY, NOW);
        Software kept = software(null, null);
        kept.changePreservation(PreservationStatus.DONATIONWARE, NOW);
        kept.supplement(null, null, PreservationStatus.UNKNOWN, GAMES, SoftwareCredits.EMPTY, NOW);

        assertThat(unknown.getPreservation()).isEqualTo(PreservationStatus.MISSING_IN_ACTION);
        assertThat(known.getPreservation()).isEqualTo(PreservationStatus.IN_SALES);
        assertThat(kept.getPreservation()).isEqualTo(PreservationStatus.DONATIONWARE);
    }

    @Test
    void creditsOnlyWhoIsNotCreditedYetAndKeepsTheRolesThere() {
        Software software = software(null, null);

        software.supplement(
                null,
                null,
                PreservationStatus.UNKNOWN,
                GAMES_AND_DEMOS,
                SoftwareCredits.restore(List.of(
                        new SoftwareCreditDraft(IVAN, List.of("unknown")),
                        new SoftwareCreditDraft(ZORK, List.of("unknown")))),
                NOW);

        assertThat(software.getCredits().all())
                .containsExactly(
                        new SoftwareCreditDraft(IVAN, List.of("code")),
                        new SoftwareCreditDraft(ZORK, List.of("unknown")));
        assertThat(software.getCategories()).isEqualTo(GAMES_AND_DEMOS);
    }

    @Test
    void tellsWhatItAddedForTheReportOfTheImport() {
        Software software = software(null, null);

        Set<SoftwareSupplement> added = software.supplement(
                new SoftwareDescription("Theirs"),
                ReleaseDate.ofYear(Year.of(1990)),
                PreservationStatus.MISSING_IN_ACTION,
                GAMES_AND_DEMOS,
                SoftwareCredits.restore(List.of(new SoftwareCreditDraft(ZORK, List.of("unknown")))),
                NOW);

        assertThat(added)
                .containsExactlyInAnyOrder(
                        SoftwareSupplement.DESCRIPTION,
                        SoftwareSupplement.RELEASE_DATE,
                        SoftwareSupplement.PRESERVATION,
                        SoftwareSupplement.CATEGORIES,
                        SoftwareSupplement.CREDITS);
    }

    @Test
    void tellsNothingAddedWhenTheSoftwareLackedNothingTheSourceHas() {
        Software software = software(new SoftwareDescription("Ours"), ReleaseDate.ofYear(Year.of(1987)));
        software.changePreservation(PreservationStatus.IN_SALES, NOW);

        Set<SoftwareSupplement> added = software.supplement(
                new SoftwareDescription("Theirs"),
                ReleaseDate.ofYear(Year.of(1990)),
                PreservationStatus.MISSING_IN_ACTION,
                GAMES,
                SoftwareCredits.restore(List.of(new SoftwareCreditDraft(IVAN, List.of("unknown")))),
                NOW);

        assertThat(added).isEmpty();
    }

    private static Software software(@Nullable SoftwareDescription description, @Nullable ReleaseDate date) {
        Software software = Software.create(
                new SoftwareId(UUID.randomUUID()),
                new SoftwareTitle("Elite"),
                description,
                date,
                NO_HARDWARE,
                GAMES,
                SoftwareCredits.restore(List.of(new SoftwareCreditDraft(IVAN, List.of("code")))),
                BY_OTHER,
                NOW);
        software.pullEvents();
        return software;
    }

    private static SoftwareReference reference(int n) {
        return new SoftwareReference(
                SoftwareReferenceType.AUTHOR_LABEL,
                new SoftwareReferenceId(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n))));
    }

    private static CategoryId category(int n) {
        return new CategoryId(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n)));
    }
}
