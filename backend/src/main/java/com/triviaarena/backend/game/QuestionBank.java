package com.triviaarena.backend.game;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class QuestionBank {

    private static final List<String> CATEGORIES = List.of(
            "Geography",
            "Science",
            "History",
            "Movies & TV",
            "Sports",
            "Music",
            "Food & Drink",
            "Literature",
            "Technology",
            "Art & Architecture",
            "Mythology",
            "Animals");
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
                    2),
            new Question(
                    "sport-100",
                    "Sports",
                    100,
                    "How many players are on a standard soccer team on the field at once?",
                    List.of("9", "10", "11", "12"),
                    2),
            new Question(
                    "sport-200",
                    "Sports",
                    200,
                    "In which sport would you perform a 'slam dunk'?",
                    List.of("Tennis", "Basketball", "Golf", "Cricket"),
                    1),
            new Question("sport-300", "Sports", 300, "How many rings are on the Olympic flag?", List.of("4", "5", "6", "7"), 1),
            new Question(
                    "sport-400",
                    "Sports",
                    400,
                    "Which country has won the most FIFA World Cup titles?",
                    List.of("Germany", "Argentina", "Brazil", "Italy"),
                    2),
            new Question(
                    "sport-500",
                    "Sports",
                    500,
                    "In tennis, what is the term for a score of zero?",
                    List.of("Deuce", "Ace", "Love", "Fault"),
                    2),
            new Question(
                    "music-100", "Music", 100, "How many strings does a standard guitar have?", List.of("4", "5", "6", "7"), 2),
            new Question(
                    "music-200",
                    "Music",
                    200,
                    "Which band released the album 'Abbey Road'?",
                    List.of("The Rolling Stones", "The Beatles", "Led Zeppelin", "Pink Floyd"),
                    1),
            new Question(
                    "music-300",
                    "Music",
                    300,
                    "Which instrument has 88 keys?",
                    List.of("Organ", "Piano", "Harpsichord", "Accordion"),
                    1),
            new Question(
                    "music-400",
                    "Music",
                    400,
                    "Who is known as the 'King of Pop'?",
                    List.of("Elvis Presley", "Prince", "Michael Jackson", "James Brown"),
                    2),
            new Question(
                    "music-500",
                    "Music",
                    500,
                    "Which composer wrote his Ninth Symphony while completely deaf?",
                    List.of("Mozart", "Bach", "Beethoven", "Brahms"),
                    2),
            new Question(
                    "food-100",
                    "Food & Drink",
                    100,
                    "What is the main ingredient in guacamole?",
                    List.of("Tomato", "Avocado", "Onion", "Lime"),
                    1),
            new Question(
                    "food-200",
                    "Food & Drink",
                    200,
                    "Sushi originated in which country?",
                    List.of("China", "Japan", "Thailand", "Korea"),
                    1),
            new Question(
                    "food-300",
                    "Food & Drink",
                    300,
                    "Which spice, derived from the crocus flower, is the most expensive by weight?",
                    List.of("Saffron", "Vanilla", "Cinnamon", "Nutmeg"),
                    0),
            new Question(
                    "food-400",
                    "Food & Drink",
                    400,
                    "What is the primary alcohol in a traditional margarita?",
                    List.of("Vodka", "Rum", "Tequila", "Gin"),
                    2),
            new Question(
                    "food-500",
                    "Food & Drink",
                    500,
                    "Champagne must come from a specific region of which country to bear that name?",
                    List.of("Italy", "France", "Spain", "Germany"),
                    1),
            new Question(
                    "lit-100",
                    "Literature",
                    100,
                    "Who wrote the 'Harry Potter' series?",
                    List.of("J.K. Rowling", "Suzanne Collins", "Roald Dahl", "C.S. Lewis"),
                    0),
            new Question(
                    "lit-200",
                    "Literature",
                    200,
                    "Who is the main protagonist of 'The Lord of the Rings' trilogy?",
                    List.of("Bilbo Baggins", "Frodo Baggins", "Samwise Gamgee", "Peregrin Took"),
                    1),
            new Question(
                    "lit-300",
                    "Literature",
                    300,
                    "Which novel begins with the line 'Call me Ishmael'?",
                    List.of("Moby-Dick", "The Old Man and the Sea", "Treasure Island", "Robinson Crusoe"),
                    0),
            new Question(
                    "lit-400",
                    "Literature",
                    400,
                    "In George Orwell's '1984', what is the name of the all-seeing figurehead of the ruling Party?",
                    List.of("Big Brother", "O'Brien", "The Chief", "Winston"),
                    0),
            new Question(
                    "lit-500", "Literature", 500, "Who wrote the epic poem 'The Odyssey'?", List.of("Virgil", "Homer", "Sophocles", "Ovid"), 1),
            new Question(
                    "tech-100",
                    "Technology",
                    100,
                    "What does 'www' stand for?",
                    List.of("World Wide Web", "Wide World Web", "World Web Wide", "Web World Wide"),
                    0),
            new Question(
                    "tech-200",
                    "Technology",
                    200,
                    "Which company created the iPhone?",
                    List.of("Samsung", "Apple", "Google", "Microsoft"),
                    1),
            new Question(
                    "tech-300",
                    "Technology",
                    300,
                    "What does 'CPU' stand for?",
                    List.of("Central Processing Unit", "Computer Personal Unit", "Central Program Utility", "Core Processing Unit"),
                    0),
            new Question(
                    "tech-400",
                    "Technology",
                    400,
                    "Who co-founded Microsoft alongside Bill Gates?",
                    List.of("Steve Jobs", "Paul Allen", "Larry Page", "Jeff Bezos"),
                    1),
            new Question(
                    "tech-500", "Technology", 500, "What year was the first iPhone released?", List.of("2005", "2006", "2007", "2008"), 2),
            new Question(
                    "art-100",
                    "Art & Architecture",
                    100,
                    "Who painted the Mona Lisa?",
                    List.of("Michelangelo", "Leonardo da Vinci", "Raphael", "Donatello"),
                    1),
            new Question(
                    "art-200",
                    "Art & Architecture",
                    200,
                    "Which artist famously cut off part of his own ear?",
                    List.of("Pablo Picasso", "Claude Monet", "Vincent van Gogh", "Salvador Dali"),
                    2),
            new Question(
                    "art-300",
                    "Art & Architecture",
                    300,
                    "The Eiffel Tower is located in which city?",
                    List.of("London", "Paris", "Rome", "Berlin"),
                    1),
            new Question(
                    "art-400",
                    "Art & Architecture",
                    400,
                    "Which art movement is Salvador Dali most associated with?",
                    List.of("Cubism", "Surrealism", "Impressionism", "Baroque"),
                    1),
            new Question(
                    "art-500",
                    "Art & Architecture",
                    500,
                    "Who sculpted 'David', the famous Renaissance statue?",
                    List.of("Donatello", "Michelangelo", "Bernini", "Raphael"),
                    1),
            new Question(
                    "myth-100",
                    "Mythology",
                    100,
                    "In Greek mythology, who is the king of the gods?",
                    List.of("Poseidon", "Hades", "Zeus", "Apollo"),
                    2),
            new Question(
                    "myth-200",
                    "Mythology",
                    200,
                    "What creature has the body of a lion and the head of a human in Egyptian mythology?",
                    List.of("Sphinx", "Minotaur", "Griffin", "Chimera"),
                    0),
            new Question(
                    "myth-300",
                    "Mythology",
                    300,
                    "In Norse mythology, who is the god of thunder?",
                    List.of("Odin", "Thor", "Loki", "Baldr"),
                    1),
            new Question(
                    "myth-400",
                    "Mythology",
                    400,
                    "Who was the Trojan prince whose abduction of Helen started the Trojan War?",
                    List.of("Hector", "Paris", "Achilles", "Priam"),
                    1),
            new Question(
                    "myth-500",
                    "Mythology",
                    500,
                    "Which Greek hero was famous for performing twelve labors?",
                    List.of("Perseus", "Theseus", "Heracles", "Jason"),
                    2),
            new Question(
                    "animal-100",
                    "Animals",
                    100,
                    "What is the largest mammal in the world?",
                    List.of("African elephant", "Blue whale", "Giraffe", "Polar bear"),
                    1),
            new Question("animal-200", "Animals", 200, "How many hearts does an octopus have?", List.of("1", "2", "3", "4"), 2),
            new Question(
                    "animal-300", "Animals", 300, "What is a group of lions called?", List.of("A pack", "A pride", "A herd", "A flock"), 1),
            new Question(
                    "animal-400",
                    "Animals",
                    400,
                    "Which bird is known for mimicking human speech and is often kept as a pet?",
                    List.of("Crow", "Parrot", "Pigeon", "Owl"),
                    1),
            new Question(
                    "animal-500",
                    "Animals",
                    500,
                    "What is the only mammal capable of true, sustained flight?",
                    List.of("Flying squirrel", "Bat", "Sugar glider", "Colugo"),
                    1));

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
