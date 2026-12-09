package exception;

/**
 * Thrown when user input fails business validation rules.
 */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
