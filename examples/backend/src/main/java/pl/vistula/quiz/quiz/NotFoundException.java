package pl.vistula.quiz.quiz;

/** Mapped to 404 Not Found by the ApiExceptionHandler. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
