package pl.vistula.quiz.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * The JSON shapes of the REST API (DTOs = data transfer objects).
 * Entities are never returned directly: the API contract stays stable even if the tables change,
 * and lazy-loaded relations cannot cause surprises during JSON serialization.
 */
public final class QuizDtos {

    private QuizDtos() {
    }

    // ---------- requests ----------

    public record GenerateQuizRequest(
            @NotBlank(message = "Topic is required")
            @Size(max = 200, message = "Topic must have at most 200 characters")
            String topic,
            @NotNull(message = "Difficulty is required (EASY, MEDIUM or HARD)")
            Difficulty difficulty,
            @NotNull(message = "Number of questions is required")
            @Min(value = 1, message = "At least 1 question")
            @Max(value = 10, message = "At most 10 questions")
            Integer questionCount) {
    }

    public record QuizRequest(
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @NotBlank(message = "Topic is required") @Size(max = 200) String topic,
            @NotNull(message = "Difficulty is required (EASY, MEDIUM or HARD)") Difficulty difficulty) {
    }

    public record QuestionRequest(
            @NotBlank(message = "Question text is required") @Size(max = 1000) String text,
            @NotBlank(message = "Option A is required") @Size(max = 500) String optionA,
            @NotBlank(message = "Option B is required") @Size(max = 500) String optionB,
            @NotBlank(message = "Option C is required") @Size(max = 500) String optionC,
            @NotBlank(message = "Option D is required") @Size(max = 500) String optionD,
            @NotBlank(message = "Correct option is required")
            @Pattern(regexp = "[ABCD]", message = "Correct option must be A, B, C or D") String correctOption,
            @Size(max = 2000) String explanation) {
    }

    // ---------- responses ----------

    public record QuizSummary(Long id, String title, String topic, Difficulty difficulty,
                              String model, Instant createdAt, int questionCount) {
    }

    public record QuestionResponse(Long id, int position, String text,
                                   String optionA, String optionB, String optionC, String optionD,
                                   String correctOption, String explanation) {
    }

    public record QuizDetail(Long id, String title, String topic, Difficulty difficulty, String model,
                             Instant createdAt, String rawResponse, List<QuestionResponse> questions) {
    }

    public record DifficultyRow(String difficulty, long quizzes, long questions) {
    }

    public record StatsResponse(long totalQuizzes, long totalQuestions, List<DifficultyRow> byDifficulty) {
    }

    // ---------- mapping ----------

    static QuizSummary toSummary(Quiz q) {
        return new QuizSummary(q.getId(), q.getTitle(), q.getTopic(), q.getDifficulty(), q.getModel(),
                q.getCreatedAt(), q.getQuestions().size());
    }

    static QuestionResponse toResponse(Question q) {
        return new QuestionResponse(q.getId(), q.getSortOrder(), q.getText(), q.getOptionA(), q.getOptionB(),
                q.getOptionC(), q.getOptionD(), q.getCorrectOption(), q.getExplanation());
    }

    static QuizDetail toDetail(Quiz q) {
        return new QuizDetail(q.getId(), q.getTitle(), q.getTopic(), q.getDifficulty(), q.getModel(),
                q.getCreatedAt(), q.getRawResponse(),
                q.getQuestions().stream().map(QuizDtos::toResponse).toList());
    }
}
