package com.triviaarena.backend.game;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.springframework.stereotype.Component;

/** The questions for every {@link Board}. Categories appear in the order they have in the board's file. */
@Component
public class QuestionBank {

    private static final List<Integer> POINT_VALUES = List.of(100, 200, 300, 400, 500);
    private static final int OPTION_COUNT = 4;
    /** The most valuable squares are never doubled, so that one answer can't decide the game. */
    private static final int MAX_DOUBLED_POINTS = 400;
    private static final int CATEGORIES_FOR_TWO_DOUBLES = 6;

    private final Random random = new Random();
    private final List<Question> questions = new ArrayList<>();
    private final Map<Board, List<Question>> bonusQuestions = new EnumMap<>(Board.class);
    private final Map<Board, List<String>> categories = new EnumMap<>(Board.class);

    public QuestionBank() {
        for (Board board : Board.values()) {
            List<Question> loaded = load(board.file());
            loaded.forEach(QuestionBank::validate);
            questions.addAll(loaded);
            List<Question> bonus = load(board.bonusFile());
            bonus.forEach(QuestionBank::validate);
            bonusQuestions.put(board, bonus);
            categories.put(board, loaded.stream().map(Question::category).distinct().toList());
        }
        // Checked across all boards, so that a category name can't be used on two of them.
        categories.values().stream().flatMap(List::stream).forEach(this::validateCategory);
    }

    public Map<Board, List<String>> categoriesByBoard() {
        return Collections.unmodifiableMap(categories);
    }

    public List<String> categories(Board board) {
        return categories.get(board);
    }

    public List<Integer> pointValues() {
        return POINT_VALUES;
    }

    /**
     * Picks one question at random for every square of these categories. Where all of them have been played, it is the
     * one played longest ago.
     *
     * @param played oldest first
     */
    public Map<BoardCell, Question> deal(List<String> categories, List<Question> played) {
        Map<BoardCell, Question> dealt = new HashMap<>();
        for (String category : categories) {
            for (int points : POINT_VALUES) {
                dealt.put(new BoardCell(category, points), pick(questions(category, points), played));
            }
        }
        return dealt;
    }

    /** Hides double points behind one square, or behind two in different categories on a big board. */
    public Set<BoardCell> dealDoubles(List<String> categories) {
        List<String> shuffled = new ArrayList<>(categories);
        Collections.shuffle(shuffled, random);
        List<Integer> points =
                POINT_VALUES.stream().filter(value -> value <= MAX_DOUBLED_POINTS).toList();
        int count = categories.size() >= CATEGORIES_FOR_TWO_DOUBLES ? 2 : 1;
        Set<BoardCell> doubles = new HashSet<>();
        for (String category : shuffled.subList(0, count)) {
            doubles.add(new BoardCell(category, points.get(random.nextInt(points.size()))));
        }
        return doubles;
    }

    /** Picks the question that ends the game, one that hasn't been played if there is any left. */
    public Question dealBonus(Board board, List<Question> played) {
        return pick(bonusQuestions(board), played);
    }

    List<Question> bonusQuestions(Board board) {
        return bonusQuestions.get(board);
    }

    private Question pick(List<Question> candidates, List<Question> played) {
        List<Question> fresh = candidates.stream().filter(q -> !played.contains(q)).toList();
        if (fresh.isEmpty()) {
            return Collections.min(candidates, Comparator.comparingInt(played::lastIndexOf));
        }
        return fresh.get(random.nextInt(fresh.size()));
    }

    List<Question> questions(String category, int points) {
        return questions.stream()
                .filter(q -> q.category().equals(category) && q.points() == points)
                .toList();
    }

    private static List<Question> load(String file) {
        try (InputStream in = QuestionBank.class.getResourceAsStream(file)) {
            return new ObjectMapper().readValue(in, new TypeReference<List<Question>>() {});
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    private void validateCategory(String category) {
        List<Integer> points = questions.stream()
                .filter(q -> q.category().equals(category))
                .map(Question::points)
                .distinct()
                .sorted()
                .toList();
        if (!points.equals(POINT_VALUES)) {
            throw new IllegalStateException(category + " needs at least one question for each of " + POINT_VALUES);
        }
    }

    private static void validate(Question question) {
        boolean valid = isComplete(question.en())
                && isComplete(question.no())
                && isComplete(question.fact())
                && question.correctOptionIndex() >= 0
                && question.correctOptionIndex() < OPTION_COUNT;
        if (!valid) {
            throw new IllegalStateException(
                    "Incomplete question: " + question.category() + " " + question.points());
        }
    }

    private static boolean isComplete(Fact fact) {
        return fact != null
                && fact.en() != null
                && !fact.en().isBlank()
                && fact.no() != null
                && !fact.no().isBlank();
    }

    private static boolean isComplete(QuestionText text) {
        return text != null
                && text.text() != null
                && !text.text().isBlank()
                && text.options() != null
                && text.options().stream().distinct().count() == OPTION_COUNT
                && text.options().size() == OPTION_COUNT;
    }
}
