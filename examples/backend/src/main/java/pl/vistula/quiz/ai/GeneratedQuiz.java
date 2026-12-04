package pl.vistula.quiz.ai;

import java.util.List;

/**
 * The structure we ask the model to return. Spring AI turns this record into a JSON schema
 * (BeanOutputConverter.getFormat()) that is added to the prompt, and later parses the
 * model's JSON answer back into these records.
 */
public record GeneratedQuiz(String title, List<GeneratedQuestion> questions) {

    public record GeneratedQuestion(
            String question,
            List<String> options,      // exactly 4 answer options, in order A, B, C, D
            String correctAnswer,      // "A", "B", "C" or "D"
            String explanation) {
    }
}
