package pl.vistula.quiz.ai;

/** The model could not be called (network, API key, rate limit, timeout). Mapped to 502. */
public class AiProviderException extends RuntimeException {
    public AiProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
