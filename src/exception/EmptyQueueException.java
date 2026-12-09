package exception;

/**
 * Thrown when dequeue or peek is requested on an empty transcription queue.
 */
public class EmptyQueueException extends Exception {

    public EmptyQueueException(String message) {
        super(message);
    }
}
