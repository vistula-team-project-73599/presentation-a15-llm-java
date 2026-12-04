package pl.vistula.quiz.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.vistula.quiz.quiz.Difficulty;
import pl.vistula.quiz.quiz.QuizDtos.GenerateQuizRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuestionRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuestionResponse;
import pl.vistula.quiz.quiz.QuizDtos.QuizDetail;
import pl.vistula.quiz.quiz.QuizDtos.QuizRequest;
import pl.vistula.quiz.quiz.QuizDtos.QuizSummary;
import pl.vistula.quiz.quiz.QuizService;

import java.net.URI;
import java.util.List;

/**
 * GET    /api/quizzes?difficulty=EASY&topic=java   list (both filters optional)
 * GET    /api/quizzes/{id}                         one quiz with its questions
 * POST   /api/quizzes/generate                     generate a quiz with the AI model -> 201
 * POST   /api/quizzes                              create an empty quiz by hand       -> 201
 * PUT    /api/quizzes/{id}                         edit title / topic / difficulty
 * DELETE /api/quizzes/{id}                         delete (questions are deleted too) -> 204
 * POST   /api/quizzes/{id}/questions               add a question by hand             -> 201
 */
@RestController
@RequestMapping("/api/quizzes")
public class QuizController {

    private final QuizService service;

    public QuizController(QuizService service) {
        this.service = service;
    }

    @GetMapping
    public List<QuizSummary> list(@RequestParam(required = false) Difficulty difficulty,
                                  @RequestParam(required = false) String topic) {
        return service.list(difficulty, topic);
    }

    @GetMapping("/{id}")
    public QuizDetail get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/generate")
    public ResponseEntity<QuizDetail> generate(@Valid @RequestBody GenerateQuizRequest request) {
        QuizDetail quiz = service.generate(request);
        return ResponseEntity.created(URI.create("/api/quizzes/" + quiz.id())).body(quiz);
    }

    @PostMapping
    public ResponseEntity<QuizDetail> create(@Valid @RequestBody QuizRequest request) {
        QuizDetail quiz = service.create(request);
        return ResponseEntity.created(URI.create("/api/quizzes/" + quiz.id())).body(quiz);
    }

    @PutMapping("/{id}")
    public QuizDetail update(@PathVariable Long id, @Valid @RequestBody QuizRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionResponse addQuestion(@PathVariable Long id, @Valid @RequestBody QuestionRequest request) {
        return service.addQuestion(id, request);
    }
}
