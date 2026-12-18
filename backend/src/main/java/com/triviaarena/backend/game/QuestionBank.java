package com.triviaarena.backend.game;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** The questions in {@code questions.json}. Categories appear in the order they have in the file. */
@Component
public class QuestionBank {

    private static final String FILE = "/questions.json";
    private static final List<Integer> POINT_VALUES = List.of(100, 200, 300, 400, 500);
    private static final int OPTION_COUNT = 4;

    private final List<Question> questions = load();
    private final List<String> categories =
            questions.stream().map(Question::category).distinct().toList();

    public QuestionBank() {
        questions.forEach(QuestionBank::validate);
        for (String category : categories) {
            List<Integer> points = questions.stream()
                    .filter(q -> q.category().equals(category))
                    .map(Question::points)
                    .sorted()
                    .toList();
            if (!points.equals(POINT_VALUES)) {
                throw new IllegalStateException(category + " needs one question for each of " + POINT_VALUES);
            }
        }
    }

    public List<String> categories() {
        return categories;
    }

    public List<Integer> pointValues() {
        return POINT_VALUES;
    }

    public Optional<Question> find(String category, int points) {
        return questions.stream()
                .filter(q -> q.category().equals(category) && q.points() == points)
                .findFirst();
    }

    private static List<Question> load() {
        try (InputStream in = QuestionBank.class.getResourceAsStream(FILE)) {
            return List.copyOf(new ObjectMapper().readValue(in, new TypeReference<List<Question>>() {}));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + FILE, e);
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
