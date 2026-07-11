package com.triviaarena.backend.game;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class QuestionBank {

    private final List<Question> questions = List.of(
            new Question(
                    "q1",
                    "What is the capital of France?",
                    List.of("Berlin", "Paris", "Madrid", "Rome"),
                    1),
            new Question(
                    "q2", "Which planet is known as the Red Planet?", List.of("Venus", "Mars", "Jupiter", "Saturn"), 1),
            new Question(
                    "q3",
                    "Who wrote 'Romeo and Juliet'?",
                    List.of("Charles Dickens", "Mark Twain", "William Shakespeare", "Jane Austen"),
                    2),
            new Question("q4", "What is the largest ocean on Earth?", List.of("Atlantic", "Indian", "Arctic", "Pacific"), 3),
            new Question("q5", "How many continents are there?", List.of("5", "6", "7", "8"), 2));

    public Question get(int index) {
        return questions.get(index);
    }

    public int size() {
        return questions.size();
    }
}
