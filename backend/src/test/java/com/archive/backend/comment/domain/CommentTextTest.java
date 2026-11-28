package com.archive.backend.comment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.archive.backend.shared.domain.error.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CommentTextTest {

    @Test
    void keepsTheTextWithoutTheSpacesAroundIt() {
        assertThat(new CommentText("  Great game!\nPlayed it in 1990.  ").value())
                .isEqualTo("Great game!\nPlayed it in 1990.");
    }

    @Test
    void takesTwoToFiveThousandCharacters() {
        assertThat(new CommentText("ok").value()).isEqualTo("ok");
        assertThat(new CommentText("a".repeat(5000)).value()).hasSize(5000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "a", " a \n"})
    void refusesATextOfLessThanTwoCharacters(String text) {
        assertThatThrownBy(() -> new CommentText(text))
                .isInstanceOfSatisfying(
                        InvalidValueException.class, e -> assertThat(e.code()).isEqualTo("comment.text-invalid"));
    }

    @Test
    void refusesATextOfMoreThanFiveThousandCharacters() {
        assertThatThrownBy(() -> new CommentText("a".repeat(5001)))
                .isInstanceOfSatisfying(
                        InvalidValueException.class, e -> assertThat(e.code()).isEqualTo("comment.text-invalid"));
    }
}
