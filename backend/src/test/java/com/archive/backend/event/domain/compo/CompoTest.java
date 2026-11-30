package com.archive.backend.event.domain.compo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.shared.domain.error.BusinessException;
import com.archive.backend.software.domain.SoftwareId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CompoTest {

    private static final EventId CC = new EventId(UUID.fromString("00000000-0000-0000-00e0-000000000001"));
    private static final EnteredWork ELITE =
            EnteredWork.restore(new SoftwareId(UUID.fromString("00000000-0000-0000-0001-000000000001")));
    private static final EnteredWork TETRIS =
            EnteredWork.restore(new SoftwareId(UUID.fromString("00000000-0000-0000-0001-000000000002")));

    private static Compo compo() {
        return new Compo(
                new CompoId(UUID.randomUUID()), CC, new CompoTitle("Tiny Intro"), CompoType.INTRO256, null, List.of());
    }

    private static CompoEntryId entryId() {
        return new CompoEntryId(UUID.randomUUID());
    }

    private static String codeOf(Throwable error) {
        return ((BusinessException) error).code();
    }

    @Test
    void worksShareAPlaceAndLeaveGapsAsTheResultsGiveThem() {
        Compo compo = compo();
        compo.enter(entryId(), ELITE, new Placement(1), null);
        compo.enter(entryId(), TETRIS, new Placement(1), new EntryNotes("Shared"));

        assertThat(compo.entries())
                .extracting(CompoEntry::getPlace)
                .containsExactly(new Placement(1), new Placement(1));
    }

    @Test
    void aWorkEntersACompoOnceAndTheEntryKeptStaysAsItWas() {
        Compo compo = compo();
        compo.enter(entryId(), ELITE, new Placement(1), new EntryNotes("Final"));

        assertThatThrownBy(() -> compo.enter(entryId(), ELITE, new Placement(5), null))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.entry-duplicate"));
        assertThat(compo.entries()).singleElement().satisfies(entry -> {
            assertThat(entry.getPlace()).isEqualTo(new Placement(1));
            assertThat(entry.getNotes()).isEqualTo(new EntryNotes("Final"));
        });
    }

    @Test
    void anEntryWithoutAPlaceStillRecordsTheParticipation() {
        Compo compo = compo();
        compo.enter(entryId(), ELITE, null, null);

        assertThat(compo.entries())
                .singleElement()
                .satisfies(entry -> assertThat(entry.getPlace()).isNull());
    }

    @Test
    void aPlaceIsOneOrMore() {
        for (int place : new int[] {0, -1}) {
            assertThatThrownBy(() -> new Placement(place))
                    .satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.place-invalid"));
        }
    }

    @Test
    void oneEntryIsCorrectedAndRemovedWithoutTouchingTheOthers() {
        Compo compo = compo();
        CompoEntryId elite =
                compo.enter(entryId(), ELITE, new Placement(1), null).getId();
        CompoEntryId tetris =
                compo.enter(entryId(), TETRIS, new Placement(2), null).getId();

        compo.correct(elite, null, new EntryNotes("Disqualified"));
        compo.remove(tetris);

        assertThat(compo.entries()).singleElement().satisfies(entry -> {
            assertThat(entry.getId()).isEqualTo(elite);
            assertThat(entry.getPlace()).isNull();
            assertThat(entry.getNotes()).isEqualTo(new EntryNotes("Disqualified"));
        });
        assertThatThrownBy(() -> compo.remove(tetris))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.entry-not-found"));
    }

    @Test
    void aNewTitleOrTypeKeepsTheEntries() {
        Compo compo = compo();
        compo.enter(entryId(), ELITE, new Placement(1), null);

        compo.edit(new CompoTitle("256 Byte Intro"), null, new ResultsUrl("https://cc.org/r"));

        assertThat(compo.getTitle()).isEqualTo(new CompoTitle("256 Byte Intro"));
        assertThat(compo.entries()).hasSize(1);
    }

    @Test
    void onlyACompoWithoutEntriesIsDeleted() {
        Compo compo = compo();
        CompoEntryId elite = compo.enter(entryId(), ELITE, null, null).getId();

        assertThatThrownBy(compo::delete).satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.has-entries"));
        compo.remove(elite);
        assertThatCode(compo::delete).doesNotThrowAnyException();
    }

    @Test
    void aWorkNotInTheArchiveIsNotEntered() {
        EnteredWorks works = new EnteredWorks(software -> false);

        assertThatThrownBy(() -> works.of(ELITE.software()))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.software-unknown"));
    }

    @Test
    void theTypesAreTheOnesOfZxArtAndAGeneralCompo() {
        assertThat(CompoType.values()).hasSize(32);
        assertThat(CompoType.of("2d_demo")).isEqualTo(CompoType.TWO_D_DEMO);
        assertThatThrownBy(() -> CompoType.of("teleport"))
                .satisfies(e -> assertThat(codeOf(e)).isEqualTo("compo.type-unknown"));
    }
}
