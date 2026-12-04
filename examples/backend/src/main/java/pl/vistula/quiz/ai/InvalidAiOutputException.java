package pl.vistula.quiz.ai;

import java.util.List;

/** The model answered, but the answer is unusable (not JSON, wrong shape). Mapped to 502. */
public class InvalidAiOutputException extends RuntimeException {

    private final String rawResponse;
    private final List<String> problems;

    public InvalidAiOutputException(String message, String rawResponse, List<String> problems) {
        super(message);
        this.rawResponse = rawResponse;
        this.problems = problems;
    }

    public String getRawResponse() { return rawResponse; }
    public List<String> getProblems() { return problems; }
}
