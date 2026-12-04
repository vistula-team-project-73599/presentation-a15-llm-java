package pl.vistula.quiz;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.vistula.quiz.ai.AiProviderException;
import pl.vistula.quiz.ai.GeneratedQuiz;
import pl.vistula.quiz.ai.QuizGenerator;
import pl.vistula.quiz.ai.QuizGenerator.GenerationResult;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Error scenarios we cannot reliably trigger with a real model:
 * the provider is down, or it keeps returning a broken quiz. The generator is replaced by a Mockito mock.
 */
@SpringBootTest(properties = {
        "app.ai.provider=fake",
        "spring.datasource.url=jdbc:h2:mem:failtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class AiFailureTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    QuizGenerator generator;

    private static final String REQUEST = """
            {"topic": "Databases", "difficulty": "EASY", "questionCount": 1}
            """;

    private static GenerationResult result(String correctAnswer) {
        var q = new GeneratedQuiz.GeneratedQuestion("What is SQL?", List.of("A language", "A fruit", "A car", "A city"),
                correctAnswer, "SQL is a query language.");
        return new GenerationResult(new GeneratedQuiz("Databases", List.of(q)), "{...raw...}");
    }

    @Test
    void providerDownReturns502() throws Exception {
        when(generator.generate(anyString(), any(), anyInt()))
                .thenThrow(new AiProviderException("401 Unauthorized - invalid API key", null));

        mvc.perform(post("/api/quizzes/generate").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("401 Unauthorized - invalid API key"));
    }

    @Test
    void invalidOutputIsRetriedOnceThenReturns502() throws Exception {
        when(generator.generate(anyString(), any(), anyInt())).thenReturn(result("Z"));   // always invalid

        mvc.perform(post("/api/quizzes/generate").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.problems[0]").value("Question 1: correctAnswer must be A, B, C or D"));

        verify(generator, times(2)).generate(anyString(), any(), anyInt());
    }

    @Test
    void secondAttemptCanSucceed() throws Exception {
        when(generator.modelName()).thenReturn("mock-model");
        when(generator.generate(anyString(), any(), anyInt()))
                .thenReturn(result("Z"))     // 1st attempt: invalid
                .thenReturn(result("A"));    // 2nd attempt: valid

        mvc.perform(post("/api/quizzes/generate").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.model").value("mock-model"));
    }
}
