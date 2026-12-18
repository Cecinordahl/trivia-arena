package com.triviaarena.backend.game;

import static org.assertj.core.api.Assertions.assertThat;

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
}
