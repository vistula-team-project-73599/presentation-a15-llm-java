package pl.vistula.quiz.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Never trust model output: it is probabilistic and can be incomplete or wrong in shape.
 * This class checks the parsed quiz BEFORE anything is saved to the database.
 * It returns a list of problems (empty list = valid).
 */
@Component
public class QuizOutputValidator {

    private static final Set<String> LETTERS = Set.of("A", "B", "C", "D");

    public List<String> validate(GeneratedQuiz quiz, int expectedQuestions) {
        List<String> errors = new ArrayList<>();
        if (quiz == null) {
            errors.add("No quiz was returned");
            return errors;
        }
        if (isBlank(quiz.title())) {
            errors.add("Title is missing");
        }
        if (quiz.questions() == null || quiz.questions().isEmpty()) {
            errors.add("No questions were returned");
            return errors;
        }
        if (quiz.questions().size() != expectedQuestions) {
            errors.add("Expected " + expectedQuestions + " questions but got " + quiz.questions().size());
        }

        int number = 1;
        for (GeneratedQuiz.GeneratedQuestion q : quiz.questions()) {
            String prefix = "Question " + number + ": ";
            if (q == null) {
                errors.add(prefix + "is empty");
                number++;
                continue;
            }
            if (isBlank(q.question())) {
                errors.add(prefix + "text is missing");
            }
            if (q.options() == null || q.options().size() != 4) {
                errors.add(prefix + "must have exactly 4 options");
            } else {
                Set<String> unique = new HashSet<>();
                for (String option : q.options()) {
                    if (isBlank(option)) {
                        errors.add(prefix + "has an empty option");
                    } else if (!unique.add(option.trim().toLowerCase())) {
                        errors.add(prefix + "has duplicate options");
                    }
                }
            }
            if (q.correctAnswer() == null || !LETTERS.contains(q.correctAnswer().trim().toUpperCase())) {
                errors.add(prefix + "correctAnswer must be A, B, C or D");
            }
            number++;
        }
        return errors;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
