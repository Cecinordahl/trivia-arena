package com.triviaarena.backend.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    void everySquareHasTwoDifferentQuestions() {
        for (Board board : Board.values()) {
            for (String category : questionBank.categories(board)) {
                for (int points : questionBank.pointValues()) {
                    assertThat(questionBank.questions(category, points))
                            .as(category + " " + points)
                            .hasSize(2)
                            .extracting(Question::en)
                            .doesNotHaveDuplicates();
                }
            }
        }
    }

    @Test
    void dealingAvoidsQuestionsOnlyWhereThereIsAnAlternative() {
        List<String> categories = List.of("The Nativity", "Geography");
        Map<BoardCell, Question> first = questionBank.deal(categories, List.of());
        assertThat(first).hasSize(10);
        first.forEach((cell, question) -> {
            assertThat(question.category()).isEqualTo(cell.category());
            assertThat(question.points()).isEqualTo(cell.points());
        });

        Question nativity = first.get(new BoardCell("The Nativity", 300));
        List<Question> allGeography300 = questionBank.questions("Geography", 300);
        List<Question> avoid = new ArrayList<>(allGeography300);
        avoid.add(nativity);
        Map<BoardCell, Question> second = questionBank.deal(categories, avoid);
        assertThat(second.get(new BoardCell("The Nativity", 300))).isNotEqualTo(nativity);
        assertThat(second.get(new BoardCell("Geography", 300))).isIn(allGeography300);
    }
}
