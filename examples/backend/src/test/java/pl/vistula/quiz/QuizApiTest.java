package pl.vistula.quiz;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API tests through the whole stack (controller -> service -> H2 database) with the FAKE provider:
 * no API key, no network, same result every run.
 */
@SpringBootTest(properties = {
        "app.ai.provider=fake",
        "spring.datasource.url=jdbc:h2:mem:apitest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class QuizApiTest {

    @Autowired
    MockMvc mvc;

    private static final String INVALID_BODY = """
            {"topic": "", "difficulty": "EASY", "questionCount": 50}
            """;

    private long generate(String topic, String difficulty, int count) throws Exception {
        String json = mvc.perform(post("/api/quizzes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"topic": "%s", "difficulty": "%s", "questionCount": %d}
                                """.formatted(topic, difficulty, count)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.questions", hasSize(count)))
                .andExpect(jsonPath("$.model").value("fake-provider"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) com.jayway.jsonpath.JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void generateThenReadQuiz() throws Exception {
        long id = generate("Photosynthesis", "EASY", 3);

        mvc.perform(get("/api/quizzes/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Photosynthesis"))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$.questions[0].correctOption").value("A"));
    }

    @Test
    void listCanBeFilteredByDifficultyAndTopic() throws Exception {
        generate("Filter topic alpha", "HARD", 1);
        generate("Filter topic beta", "MEDIUM", 1);

        mvc.perform(get("/api/quizzes").param("difficulty", "HARD").param("topic", "filter topic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].topic").value("Filter topic alpha"));
    }

    @Test
    void userCanEditAQuestion() throws Exception {
        long quizId = generate("Editing", "EASY", 1);
        String json = mvc.perform(get("/api/quizzes/" + quizId)).andReturn().getResponse().getContentAsString();
        long questionId = ((Number) com.jayway.jsonpath.JsonPath.read(json, "$.questions[0].id")).longValue();

        mvc.perform(put("/api/questions/" + questionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "Edited?", "optionA": "1", "optionB": "2", "optionC": "3", "optionD": "4",
                                 "correctOption": "C", "explanation": "Fixed by a teacher"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Edited?"))
                .andExpect(jsonPath("$.correctOption").value("C"));
    }

    @Test
    void deleteReturns204AndThen404() throws Exception {
        long id = generate("To delete", "EASY", 1);
        mvc.perform(delete("/api/quizzes/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/quizzes/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidRequestReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/quizzes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_BODY))   // empty topic, 50 questions
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.topic").value("Topic is required"))
                .andExpect(jsonPath("$.fieldErrors.questionCount").value("At most 10 questions"));
    }

    @Test
    void unknownDifficultyReturns400() throws Exception {
        mvc.perform(get("/api/quizzes").param("difficulty", "IMPOSSIBLE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void manualQuizAndQuestion() throws Exception {
        String json = mvc.perform(post("/api/quizzes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Hand-made", "topic": "Manual", "difficulty": "MEDIUM"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.model").value("manual"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) com.jayway.jsonpath.JsonPath.read(json, "$.id")).longValue();

        mvc.perform(post("/api/quizzes/" + id + "/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text": "2 + 2 = ?", "optionA": "3", "optionB": "4", "optionC": "5", "optionD": "22",
                                 "correctOption": "B"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(1));
    }

    @Test
    void statsUseSqlGroupBy() throws Exception {
        generate("Stats", "MEDIUM", 2);
        mvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byDifficulty[?(@.difficulty == 'MEDIUM')]").exists());
    }
}
