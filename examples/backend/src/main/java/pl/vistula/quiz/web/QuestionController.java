package pl.vistula.quiz.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.vistula.quiz.quiz.QuizDtos.QuestionRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuestionResponse;
import pl.vistula.quiz.quiz.QuizService;

/** PUT /api/questions/{id} edits a question (e.g. fix an AI mistake); DELETE removes it. */
@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuizService service;

    public QuestionController(QuizService service) {
        this.service = service;
    }

    @PutMapping("/{id}")
    public QuestionResponse update(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return service.updateQuestion(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteQuestion(id);
    }
}
