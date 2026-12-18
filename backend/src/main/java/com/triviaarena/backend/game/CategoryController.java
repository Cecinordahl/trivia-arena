package com.triviaarena.backend.game;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController {

    private final QuestionBank questionBank;

    public CategoryController(QuestionBank questionBank) {
        this.questionBank = questionBank;
    }

    /** The categories a host can choose from when creating a game. */
    @GetMapping("/api/categories")
    public List<String> categories() {
        return questionBank.categories();
    }
}
