package pl.vistula.quiz;

import org.junit.jupiter.api.Test;
import pl.vistula.quiz.ai.GeneratedQuiz;
import pl.vistula.quiz.ai.GeneratedQuiz.GeneratedQuestion;
import pl.vistula.quiz.ai.QuizOutputValidator;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Plain unit tests (no Spring, no database, no model): fast and deterministic. */
class QuizOutputValidatorTest {

    private final QuizOutputValidator validator = new QuizOutputValidator();

    private static GeneratedQuestion good(int i) {
        return new GeneratedQuestion("Question " + i + "?", List.of("a" + i, "b" + i, "c" + i, "d" + i), "B", "Because.");
    }

    @Test
    void acceptsValidQuiz() {
        GeneratedQuiz quiz = new GeneratedQuiz("Java basics", List.of(good(1), good(2)));
        assertThat(validator.validate(quiz, 2)).isEmpty();
    }

    @Test
    void rejectsWrongNumberOfQuestions() {
        GeneratedQuiz quiz = new GeneratedQuiz("Java basics", List.of(good(1)));
        assertThat(validator.validate(quiz, 3)).contains("Expected 3 questions but got 1");
    }

    @Test
    void rejectsWrongNumberOfOptions() {
        GeneratedQuestion bad = new GeneratedQuestion("Q?", List.of("a", "b", "c"), "A", "x");
        assertThat(validator.validate(new GeneratedQuiz("T", List.of(bad)), 1))
                .contains("Question 1: must have exactly 4 options");
    }

    @Test
    void rejectsInvalidCorrectAnswer() {
        GeneratedQuestion bad = new GeneratedQuestion("Q?", List.of("a", "b", "c", "d"), "E", "x");
        assertThat(validator.validate(new GeneratedQuiz("T", List.of(bad)), 1))
                .contains("Question 1: correctAnswer must be A, B, C or D");
    }

    @Test
    void rejectsDuplicateOptions() {
        GeneratedQuestion bad = new GeneratedQuestion("Q?", List.of("Paris", "paris ", "Rome", "Oslo"), "A", "x");
        assertThat(validator.validate(new GeneratedQuiz("T", List.of(bad)), 1))
                .contains("Question 1: has duplicate options");
    }

    @Test
    void rejectsMissingQuiz() {
        assertThat(validator.validate(null, 1)).containsExactly("No quiz was returned");
    }
}
