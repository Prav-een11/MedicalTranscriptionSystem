package exception;

/**
 * Thrown when attempting to insert a duplicate record that violates uniqueness rules.
 */
public class DuplicateRecordException extends Exception {

    public DuplicateRecordException(String message) {
        super(message);
    }
}
