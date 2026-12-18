package com.triviaarena.backend.game;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController {

    private final QuestionBank questionBank;

    public CategoryController(QuestionBank questionBank) {
        this.questionBank = questionBank;
    }

    /** The categories a host can choose from when creating a game, for each board. */
    @GetMapping("/api/categories")
    public Map<Board, List<String>> categories() {
        return questionBank.categoriesByBoard();
    }
}
