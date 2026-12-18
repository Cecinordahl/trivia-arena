package com.triviaarena.backend.game;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** The questions for every {@link Board}. Categories appear in the order they have in the board's file. */
@Component
public class QuestionBank {

    private static final List<Integer> POINT_VALUES = List.of(100, 200, 300, 400, 500);
    private static final int OPTION_COUNT = 4;

    private final List<Question> questions = new ArrayList<>();
    private final Map<Board, List<String>> categories = new EnumMap<>(Board.class);

    public QuestionBank() {
        for (Board board : Board.values()) {
            List<Question> loaded = load(board.file());
            loaded.forEach(QuestionBank::validate);
            questions.addAll(loaded);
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

    /** Whether all of these categories exist and belong to the same board. */
    public boolean areOnOneBoard(List<String> chosen) {
        return categories.values().stream().anyMatch(available -> available.containsAll(chosen));
    }

    public List<Integer> pointValues() {
        return POINT_VALUES;
    }

    public Optional<Question> find(String category, int points) {
        return questions.stream()
                .filter(q -> q.category().equals(category) && q.points() == points)
                .findFirst();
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
                .sorted()
                .toList();
        if (!points.equals(POINT_VALUES)) {
            throw new IllegalStateException(category + " needs one question for each of " + POINT_VALUES);
        }
    }

    private static void validate(Question question) {
        boolean valid = isComplete(question.en())
                && isComplete(question.no())
                && question.correctOptionIndex() >= 0
                && question.correctOptionIndex() < OPTION_COUNT;
        if (!valid) {
            throw new IllegalStateException(
                    "Incomplete question: " + question.category() + " " + question.points());
        }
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
