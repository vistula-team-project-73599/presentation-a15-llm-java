package pl.vistula.quiz.ai;

import pl.vistula.quiz.quiz.Difficulty;

/**
 * Service boundary between our application and "some AI".
 * The rest of the code only knows this interface, so the provider can be swapped
 * (real model via Spring AI, or a fake one for tests) without changing anything else.
 */
public interface QuizGenerator {

    GenerationResult generate(String topic, Difficulty difficulty, int questionCount);

    /** Name shown in the UI and saved with each quiz, e.g. "openai/gpt-oss-120b". */
    String modelName();

    /** What the generator returned: the parsed quiz plus the raw text, for debugging. */
    record GenerationResult(GeneratedQuiz quiz, String rawResponse) {
    }
}
