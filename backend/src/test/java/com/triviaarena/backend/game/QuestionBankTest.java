package com.triviaarena.backend.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuestionBankTest {

    private final QuestionBank questionBank = new QuestionBank();

    @Test
    void everyBoardHasItsOwnCategories() {
        assertThat(questionBank.categories(Board.CLASSIC)).hasSize(12).contains("Geography");
        assertThat(questionBank.categories(Board.CHRISTMAS))
                .hasSize(11)
                .contains("Nordic Christmas")
                .doesNotContainAnyElementsOf(questionBank.categories(Board.CLASSIC));
    }

    @Test
    void categoriesMustExistAndComeFromOneBoard() {
        assertThat(questionBank.areOnOneBoard(List.of("Geography", "Music"))).isTrue();
        assertThat(questionBank.areOnOneBoard(List.of("Christmas Songs", "The Nativity"))).isTrue();
        assertThat(questionBank.areOnOneBoard(List.of("Geography", "The Nativity"))).isFalse();
        assertThat(questionBank.areOnOneBoard(List.of("Nope"))).isFalse();
    }
}
