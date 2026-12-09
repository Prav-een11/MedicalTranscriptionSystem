package exception;

/**
 * Thrown when a requested entity (Doctor, AudioFile, Transcriptionist, Request, Report) is not found.
 */
public class ResourceNotFoundException extends Exception {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
