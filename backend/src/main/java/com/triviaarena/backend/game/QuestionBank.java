package com.triviaarena.backend.game;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class QuestionBank {

    private static final List<String> CATEGORIES = List.of("Geography", "Science", "History", "Movies & TV");
    private static final List<Integer> POINT_VALUES = List.of(100, 200, 300, 400, 500);

    private final List<Question> questions = List.of(
            new Question(
                    "geo-100", "Geography", 100, "What is the capital of France?", List.of("Berlin", "Paris", "Madrid", "Rome"), 1),
            new Question(
                    "geo-200",
                    "Geography",
                    200,
                    "Which continent is the Sahara Desert located on?",
                    List.of("Asia", "Africa", "South America", "Australia"),
                    1),
            new Question(
                    "geo-300",
                    "Geography",
                    300,
                    "What is the longest river in the world?",
                    List.of("Amazon", "Yangtze", "Nile", "Mississippi"),
                    2),
            new Question(
                    "geo-400",
                    "Geography",
                    400,
                    "Which country has the most time zones (including its overseas territories)?",
                    List.of("Russia", "United States", "France", "China"),
                    2),
            new Question(
                    "geo-500",
                    "Geography",
                    500,
                    "What is the smallest country in the world by area?",
                    List.of("Monaco", "San Marino", "Liechtenstein", "Vatican City"),
                    3),
            new Question(
                    "sci-100",
                    "Science",
                    100,
                    "Which planet is known as the Red Planet?",
                    List.of("Venus", "Mars", "Jupiter", "Saturn"),
                    1),
            new Question(
                    "sci-200",
                    "Science",
                    200,
                    "What gas do plants absorb from the atmosphere?",
                    List.of("Oxygen", "Nitrogen", "Carbon dioxide", "Hydrogen"),
                    2),
            new Question(
                    "sci-300", "Science", 300, "What is the chemical symbol for gold?", List.of("Ag", "Gd", "Au", "Go"), 2),
            new Question(
                    "sci-400",
                    "Science",
                    400,
                    "What is the powerhouse of the cell?",
                    List.of("Nucleus", "Ribosome", "Golgi apparatus", "Mitochondria"),
                    3),
            new Question(
                    "sci-500",
                    "Science",
                    500,
                    "Which subatomic particle has no electric charge and is found in an atom's nucleus?",
                    List.of("Electron", "Proton", "Neutron", "Positron"),
                    2),
            new Question(
                    "hist-100",
                    "History",
                    100,
                    "In what year did World War II end?",
                    List.of("1943", "1945", "1947", "1950"),
                    1),
            new Question(
                    "hist-200",
                    "History",
                    200,
                    "Who was the first President of the United States?",
                    List.of("Thomas Jefferson", "John Adams", "George Washington", "Benjamin Franklin"),
                    2),
            new Question(
                    "hist-300",
                    "History",
                    300,
                    "Which ancient civilization built the pyramids of Giza?",
                    List.of("Romans", "Egyptians", "Greeks", "Mayans"),
                    1),
            new Question(
                    "hist-400", "History", 400, "The Berlin Wall fell in which year?", List.of("1987", "1989", "1991", "1993"), 1),
            new Question(
                    "hist-500",
                    "History",
                    500,
                    "Which Byzantine Emperor is famous for codifying Roman law in the 6th century?",
                    List.of("Constantine I", "Justinian I", "Theodosius I", "Heraclius"),
                    1),
            new Question(
                    "movie-100",
                    "Movies & TV",
                    100,
                    "Who directed 'Jaws' and 'E.T.'?",
                    List.of("George Lucas", "Steven Spielberg", "James Cameron", "Ridley Scott"),
                    1),
            new Question(
                    "movie-200",
                    "Movies & TV",
                    200,
                    "Which of these is one of the highest-grossing films of all time?",
                    List.of("Avatar", "The Godfather", "Casablanca", "Psycho"),
                    0),
            new Question(
                    "movie-300",
                    "Movies & TV",
                    300,
                    "Which HBO series features House Stark and House Lannister?",
                    List.of("The Wire", "Game of Thrones", "Rome", "Succession"),
                    1),
            new Question(
                    "movie-400",
                    "Movies & TV",
                    400,
                    "Who played the Joker in 'The Dark Knight' (2008)?",
                    List.of("Jared Leto", "Joaquin Phoenix", "Heath Ledger", "Jack Nicholson"),
                    2),
            new Question(
                    "movie-500",
                    "Movies & TV",
                    500,
                    "Which 1994 Quentin Tarantino film has a nonlinear narrative and won the Palme d'Or?",
                    List.of("Reservoir Dogs", "Kill Bill", "Pulp Fiction", "Jackie Brown"),
                    2));

    public List<String> categories() {
        return CATEGORIES;
    }

    public List<Integer> pointValues() {
        return POINT_VALUES;
    }

    public Optional<Question> find(String category, int points) {
        return questions.stream()
                .filter(q -> q.category().equals(category) && q.points() == points)
                .findFirst();
    }

    public int totalCells() {
        return questions.size();
    }
}
