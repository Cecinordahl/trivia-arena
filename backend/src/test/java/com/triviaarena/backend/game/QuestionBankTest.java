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
        assertThat(questionBank.categories(Board.YEAR_2026)).hasSize(6).allMatch(category -> category.endsWith(" 2026"));
    }

    @Test
    void everySquareHasSeveralDifferentQuestions() {
        for (Board board : Board.values()) {
            int perSquare = board == Board.YEAR_2026 ? 2 : 3;
            for (String category : questionBank.categories(board)) {
                for (int points : questionBank.pointValues()) {
                    assertThat(questionBank.questions(category, points))
                            .as(category + " " + points)
                            .hasSize(perSquare)
                            .extracting(Question::en)
                            .doesNotHaveDuplicates();
                }
            }
        }
    }

    @Test
    void everyQuestionHasItsOwnFact() {
        List<Question> all = new ArrayList<>();
        for (Board board : Board.values()) {
            all.addAll(questionBank.bonusQuestions(board));
            for (String category : questionBank.categories(board)) {
                for (int points : questionBank.pointValues()) {
                    all.addAll(questionBank.questions(category, points));
                }
            }
        }
        assertThat(all).extracting(question -> question.fact().en()).doesNotHaveDuplicates();
        assertThat(all).extracting(question -> question.fact().no()).doesNotHaveDuplicates();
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

    @Test
    void nothingRepeatsUntilEverythingHasBeenPlayed() {
        List<String> categories = questionBank.categories(Board.CHRISTMAS);
        List<Question> played = new ArrayList<>();
        for (int game = 0; game < 3; game++) {
            played.addAll(questionBank.deal(categories, played).values());
        }
        assertThat(played).hasSize(165).doesNotHaveDuplicates();
        // The fourth game is the first one over again, as that was the longest ago.
        assertThat(questionBank.deal(categories, played).values())
                .containsExactlyInAnyOrderElementsOf(played.subList(0, 55));
    }

    @Test
    void aYearGivesTwoGamesWithoutRepeats() {
        List<String> categories = questionBank.categories(Board.YEAR_2026);
        List<Question> played = new ArrayList<>();
        for (int game = 0; game < 2; game++) {
            played.addAll(questionBank.deal(categories, played).values());
        }
        assertThat(played).hasSize(60).doesNotHaveDuplicates();
    }

    @Test
    void doublesAreNeverOnTheMostValuableSquares() {
        List<String> all = questionBank.categories(Board.CLASSIC);
        for (int i = 0; i < 200; i++) {
            assertThat(questionBank.dealDoubles(all.subList(0, 5))).hasSize(1);
            assertThat(questionBank.dealDoubles(all.subList(0, 6)))
                    .hasSize(2)
                    .allMatch(cell -> cell.points() <= 400)
                    .extracting(BoardCell::category)
                    .doesNotHaveDuplicates()
                    .isSubsetOf(all.subList(0, 6));
        }
    }

    @Test
    void everyBoardHasDifferentBonusQuestionsWorth300() {
        for (Board board : Board.values()) {
            List<Question> bonus = questionBank.bonusQuestions(board);
            assertThat(bonus).hasSize(8).allMatch(question -> question.points() == 300).doesNotHaveDuplicates();
            assertThat(questionBank.dealBonus(board, bonus.subList(1, 8))).isEqualTo(bonus.getFirst());
            assertThat(questionBank.dealBonus(board, bonus)).isIn(bonus);
        }
    }
}
