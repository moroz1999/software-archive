package com.archive.backend.software.domain;

import static com.archive.backend.journal.JournalTesting.NOW;
import static com.archive.backend.user.TestActors.ADMIN;
import static com.archive.backend.user.TestActors.BY_OTHER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.category.domain.CategoryLine;
import com.archive.backend.category.domain.CategorySet;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.HardwareSet;
import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.domain.error.NotFoundException;
import com.archive.backend.shared.domain.error.RuleViolationException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SoftwareTest {

    private static final SoftwareId ID = new SoftwareId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final Platform VECTOR = Platform.VECTOR;
    private static final Platform BK = Platform.BK;
    private static final ReleaseId ORIGINAL = new ReleaseId(UUID.fromString("00000000-0000-0000-0000-000000000011"));
    private static final ReleaseId AY_MOD = new ReleaseId(UUID.fromString("00000000-0000-0000-0000-000000000012"));
    private static final HardwareCode AY = new HardwareCode("ay8910");
    private static final HardwareCode VECTOR_06C = new HardwareCode("vector06c");
    private static final HardwareCode BK0011M = new HardwareCode("bk0011m");

    // Sets the reference book has already checked: the rules under test are those of the software itself.
    private static final HardwareSet NO_VECTOR_HARDWARE = HardwareSet.restore(VECTOR, Set.of());
    private static final HardwareSet NO_BK_HARDWARE = HardwareSet.restore(BK, Set.of());
    private static final HardwareSet VECTOR_AY = HardwareSet.restore(VECTOR, Set.of(AY));
    private static final HardwareSet VECTOR_06C_SET = HardwareSet.restore(VECTOR, Set.of(VECTOR_06C));
    private static final HardwareSet BK_0011M = HardwareSet.restore(BK, Set.of(BK0011M));

    private static final ReleaseContent ORIGINAL_CONTENT = content(ReleaseType.ORIGINAL);
    private static final ReleaseContent AY_MOD_CONTENT = new ReleaseContent(
            new ReleaseTitle("Elite AY"),
            new ReleaseVersion("1.1"),
            ReleaseType.MOD,
            ReleaseDate.ofDay(LocalDate.of(1990, 3, 1)),
            new ReleaseDescription("With AY music"));

    private static ReleaseContent content(ReleaseType type) {
        return new ReleaseContent(null, null, type, null, null);
    }

    private static Software elite() {
        return Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                NO_VECTOR_HARDWARE,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);
    }

    private static Software eliteWithAyMod() {
        Software software = elite();
        software.addRelease(AY_MOD, AY_MOD_CONTENT, VECTOR_AY, BY_OTHER, NOW);
        return software;
    }

    @Test
    void isCreatedWithItsTitleDescriptionReleaseDateAndPlatform() {
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                new SoftwareDescription("Space trading"),
                ReleaseDate.ofDay(LocalDate.of(1985, 9, 20)),
                NO_VECTOR_HARDWARE,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);

        assertThat(software.getId()).isEqualTo(ID);
        assertThat(software.getTitle()).isEqualTo(new SoftwareTitle("Elite"));
        assertThat(software.getDescription()).isEqualTo(new SoftwareDescription("Space trading"));
        assertThat(software.getReleaseDate()).isEqualTo(ReleaseDate.ofDay(LocalDate.of(1985, 9, 20)));
        assertThat(software.getPlatform()).isEqualTo(VECTOR);
    }

    @Test
    void takesItsPlatformFromItsHardware() {
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                VECTOR_06C_SET,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);

        assertThat(software.getPlatform()).isEqualTo(VECTOR);
        assertThat(software.getHardware()).isEqualTo(VECTOR_06C_SET);
    }

    @Test
    void isCreatedWithoutReleases() {
        assertThat(elite().getReleases()).isEmpty();
    }

    @Test
    void editingReplacesTitleDescriptionReleaseDateAndHardware() {
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                new SoftwareDescription("Space trading"),
                ReleaseDate.ofDay(LocalDate.of(1985, 9, 20)),
                VECTOR_06C_SET,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);

        software.edit(new SoftwareTitle("Elite Plus"), null, null, VECTOR_AY, CategorySet.EMPTY, NOW);

        assertThat(software.getId()).isEqualTo(ID);
        assertThat(software.getTitle()).isEqualTo(new SoftwareTitle("Elite Plus"));
        assertThat(software.getDescription()).isNull();
        assertThat(software.getReleaseDate()).isNull();
        assertThat(software.getHardware()).isEqualTo(VECTOR_AY);
    }

    @Test
    void isCreatedWithAnUnknownPreservationStatus() {
        assertThat(elite().getPreservation()).isEqualTo(PreservationStatus.UNKNOWN);
    }

    @Test
    void isCreatedWithAnUnknownLineage() {
        assertThat(elite().getLineage()).isEqualTo(SoftwareLineage.UNKNOWN);
    }

    @Test
    void changesAndClearsItsLineage() {
        Software software = elite();
        SoftwareLineage port = new SoftwareLineage(
                LineageKind.PORT,
                LineageReliability.RELIABLE,
                Set.of(LineageRework.GRAPHICS_AND_SOUND_CHANGED),
                new LineageSource("Elite (Acornsoft, 1984), BBC Micro"));

        software.changeLineage(port, NOW);
        assertThat(software.getLineage()).isEqualTo(port);

        software.changeLineage(SoftwareLineage.UNKNOWN, NOW);
        assertThat(software.getLineage()).isEqualTo(SoftwareLineage.UNKNOWN);
    }

    @Test
    void changesItsPreservationStatus() {
        Software software = elite();

        software.changePreservation(PreservationStatus.MISSING_IN_ACTION, NOW);

        assertThat(software.getPreservation()).isEqualTo(PreservationStatus.MISSING_IN_ACTION);
    }

    @Test
    void addsReleasesWithWhatTheyStateAndTheirHardware() {
        Software software = elite();

        software.addRelease(ORIGINAL, ORIGINAL_CONTENT, NO_VECTOR_HARDWARE, BY_OTHER, NOW);
        software.addRelease(AY_MOD, AY_MOD_CONTENT, VECTOR_AY, BY_OTHER, NOW);

        assertThat(software.getReleases()).extracting(Release::id).containsExactly(ORIGINAL, AY_MOD);
        assertThat(software.release(AY_MOD)).hasValueSatisfying(release -> {
            assertThat(release.content()).isEqualTo(AY_MOD_CONTENT);
            assertThat(release.hardware()).isEqualTo(VECTOR_AY);
        });
    }

    @Test
    void editsARelease() {
        Software software = eliteWithAyMod();

        software.editRelease(AY_MOD, content(ReleaseType.BUGFIX), NO_VECTOR_HARDWARE, ADMIN, NOW);

        assertThat(software.release(AY_MOD)).hasValueSatisfying(release -> {
            assertThat(release.content()).isEqualTo(content(ReleaseType.BUGFIX));
            assertThat(release.hardware()).isEqualTo(NO_VECTOR_HARDWARE);
        });
    }

    @Test
    void removesARelease() {
        Software software = eliteWithAyMod();
        software.addRelease(ORIGINAL, ORIGINAL_CONTENT, NO_VECTOR_HARDWARE, BY_OTHER, NOW);

        software.removeRelease(ORIGINAL, ADMIN, NOW);

        assertThat(software.getReleases()).extracting(Release::id).containsExactly(AY_MOD);
        assertThat(software.release(ORIGINAL)).isEmpty();
    }

    @Test
    void doesNotKnowAnyOtherRelease() {
        Software software = elite();
        software.addRelease(ORIGINAL, ORIGINAL_CONTENT, NO_VECTOR_HARDWARE, BY_OTHER, NOW);

        assertThatThrownBy(() -> software.editRelease(AY_MOD, AY_MOD_CONTENT, VECTOR_AY, ADMIN, NOW))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("release.not-found"));
        assertThatThrownBy(() -> software.removeRelease(AY_MOD, ADMIN, NOW))
                .isInstanceOfSatisfying(
                        NotFoundException.class, e -> assertThat(e.code()).isEqualTo("release.not-found"));
        assertThat(software.getReleases()).extracting(Release::id).containsExactly(ORIGINAL);
    }

    @Test
    void refusesAReleaseWithHardwareOfAnotherPlatform() {
        Software software = elite();

        assertThatThrownBy(() -> software.addRelease(AY_MOD, AY_MOD_CONTENT, BK_0011M, BY_OTHER, NOW))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("hardware.unknown");
                    assertThat(e.field()).isEqualTo("hardware");
                });
        assertThat(software.getReleases()).isEmpty();
    }

    @Test
    void refusesToEditAReleaseToHardwareOfAnotherPlatform() {
        Software software = eliteWithAyMod();

        assertThatThrownBy(() -> software.editRelease(AY_MOD, content(ReleaseType.BUGFIX), BK_0011M, ADMIN, NOW))
                .isInstanceOfSatisfying(
                        RuleViolationException.class, e -> assertThat(e.code()).isEqualTo("hardware.unknown"));
        assertThat(software.release(AY_MOD)).hasValueSatisfying(release -> {
            assertThat(release.content()).isEqualTo(AY_MOD_CONTENT);
            assertThat(release.hardware()).isEqualTo(VECTOR_AY);
        });
    }

    @Test
    void takesAReleaseWithoutHardwareWhateverPlatformItsEmptySetNames() {
        Software software = elite();

        software.addRelease(ORIGINAL, ORIGINAL_CONTENT, NO_BK_HARDWARE, BY_OTHER, NOW);

        assertThat(software.getReleases()).extracting(Release::id).containsExactly(ORIGINAL);
    }

    @Test
    void cannotExistWithAReleaseOfHardwareOfAnotherPlatform() {
        assertThatThrownBy(() -> new Software(
                        ID,
                        new SoftwareTitle("Elite"),
                        null,
                        null,
                        NO_VECTOR_HARDWARE,
                        CategorySet.EMPTY,
                        SoftwareCredits.EMPTY,
                        List.of(new Release(
                                AY_MOD,
                                AY_MOD_CONTENT,
                                BK_0011M,
                                BY_OTHER,
                                Screenshots.EMPTY,
                                null,
                                SoftwareCredits.EMPTY,
                                NOW)),
                        BY_OTHER,
                        NOW))
                .isInstanceOfSatisfying(
                        RuleViolationException.class, e -> assertThat(e.code()).isEqualTo("hardware.unknown"));
    }

    @Test
    void changesThePlatformWhileNoReleaseHasHardware() {
        Software software = elite();
        software.addRelease(ORIGINAL, ORIGINAL_CONTENT, NO_VECTOR_HARDWARE, BY_OTHER, NOW);

        software.edit(new SoftwareTitle("Elite"), null, null, NO_BK_HARDWARE, CategorySet.EMPTY, NOW);

        assertThat(software.getPlatform()).isEqualTo(BK);
    }

    @Test
    void changesThePlatformTogetherWithHardwareOfTheNewPlatform() {
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                VECTOR_06C_SET,
                CategorySet.EMPTY,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);

        software.edit(new SoftwareTitle("Elite"), null, null, BK_0011M, CategorySet.EMPTY, NOW);

        assertThat(software.getPlatform()).isEqualTo(BK);
        assertThat(software.getHardware()).isEqualTo(BK_0011M);
    }

    @Test
    void keepsThePlatformWhileAReleaseHasHardware() {
        Software software = eliteWithAyMod();

        assertThatThrownBy(() -> software.edit(
                        new SoftwareTitle("Elite Plus"), null, null, NO_BK_HARDWARE, CategorySet.EMPTY, NOW))
                .isInstanceOfSatisfying(RuleViolationException.class, e -> {
                    assertThat(e.code()).isEqualTo("software.platform-locked");
                    assertThat(e.field()).isEqualTo("platform");
                });
        assertThat(software.getPlatform()).isEqualTo(VECTOR);
        assertThat(software.getTitle()).isEqualTo(new SoftwareTitle("Elite"));
    }

    @Test
    void editsTheRestOfSoftwareWhoseReleasesHaveHardwareOnTheSamePlatform() {
        Software software = eliteWithAyMod();

        software.edit(new SoftwareTitle("Elite Plus"), null, null, VECTOR_06C_SET, CategorySet.EMPTY, NOW);

        assertThat(software.getTitle()).isEqualTo(new SoftwareTitle("Elite Plus"));
        assertThat(software.getHardware()).isEqualTo(VECTOR_06C_SET);
    }

    @Test
    void isCreatedInItsCategoriesAndEditingReplacesThem() {
        CategorySet games = CategorySet.restore(List.of(new CategoryLine(new CategoryId(ORIGINAL.value()), List.of())));
        Software software = Software.create(
                ID,
                new SoftwareTitle("Elite"),
                null,
                null,
                NO_VECTOR_HARDWARE,
                games,
                SoftwareCredits.EMPTY,
                BY_OTHER,
                NOW);

        assertThat(software.getCategories()).isEqualTo(games);

        software.edit(new SoftwareTitle("Elite"), null, null, NO_VECTOR_HARDWARE, CategorySet.EMPTY, NOW);

        assertThat(software.getCategories()).isEqualTo(CategorySet.EMPTY);
    }
}
