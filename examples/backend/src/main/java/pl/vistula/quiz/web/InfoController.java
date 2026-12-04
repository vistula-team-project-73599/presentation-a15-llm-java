package pl.vistula.quiz.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.vistula.quiz.ai.QuizGenerator;
import pl.vistula.quiz.quiz.QuizDtos.StatsResponse;
import pl.vistula.quiz.quiz.QuizService;

import java.util.List;

/** GET /api/info (which provider/model is active) and GET /api/stats (SQL statistics). */
@RestController
public class InfoController {

    public record Info(String application, String version, String provider, String model, List<String> authors) {
    }

    private final QuizGenerator generator;
    private final QuizService service;
    private final String provider;

    public InfoController(QuizGenerator generator, QuizService service,
                          @Value("${app.ai.provider}") String provider) {
        this.generator = generator;
        this.service = service;
        this.provider = provider;
    }

    @GetMapping("/api/info")
    public Info info() {
        return new Info("AI Quiz Generator", "1.0.0", provider, generator.modelName(), List.of("73599", "74169"));
    }

    @GetMapping("/api/stats")
    public StatsResponse stats() {
        return service.stats();
    }
}
