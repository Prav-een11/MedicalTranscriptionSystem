package datastructures;

import exception.EmptyQueueException;
import model.TranscriptionRequest;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Manages medical transcription requests in strict First-In-First-Out (FIFO) order
 * using a genuine Java Queue backed by LinkedList.
 */
public class QueueManager {

    private final Queue<TranscriptionRequest> requestQueue;

    public QueueManager() {
        this.requestQueue = new LinkedList<>();
    }

    /**
     * Enqueue operation: adds a transcription request to the rear of the FIFO queue.
     */
    public void enqueue(TranscriptionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("TranscriptionRequest cannot be null.");
        }
        requestQueue.offer(request);
    }

    /**
     * Overloaded Enqueue operation: constructs a TranscriptionRequest and adds it to the queue.
     */
    public TranscriptionRequest enqueue(int requestId, int audioId, int doctorId, String priority, String notes) {
        TranscriptionRequest request = new TranscriptionRequest(audioId, doctorId, priority, notes);
        request.setRequestId(requestId);
        enqueue(request);
        return request;
    }

    /**
     * Dequeue operation: removes and returns the oldest request at the front of the queue.
     *
     * @throws EmptyQueueException if no requests are pending in the queue
     */
    public TranscriptionRequest dequeue() throws EmptyQueueException {
        if (requestQueue.isEmpty()) {
            throw new EmptyQueueException("Transcription Queue is empty. No pending requests to process.");
        }
        return requestQueue.poll();
    }

    /**
     * Peek operation: inspects the next pending request without removing it from the queue.
     *
     * @throws EmptyQueueException if the queue is empty
     */
    public TranscriptionRequest peek() throws EmptyQueueException {
        if (requestQueue.isEmpty()) {
            throw new EmptyQueueException("Transcription Queue is empty. Nothing to peek.");
        }
        return requestQueue.peek();
    }

    /**
     * Checks whether the queue currently has no pending requests.
     */
    public boolean isEmpty() {
        return requestQueue.isEmpty();
    }

    /**
     * Returns the current number of pending requests in the queue.
     */
    public int size() {
        return requestQueue.size();
    }

    /**
     * Synchronizes the in-memory FIFO queue with pending requests loaded from MySQL.
     */
    public void loadPendingRequests(List<TranscriptionRequest> pendingRequests) {
        requestQueue.clear();
        if (pendingRequests != null) {
            for (TranscriptionRequest request : pendingRequests) {
                requestQueue.offer(request);
            }
        }
    }

    /**
     * Checks whether an audio file is already waiting in the pending queue.
     */
    public boolean containsAudioId(int audioId) {
        for (TranscriptionRequest request : requestQueue) {
            if (request.getAudioId() == audioId) {
                return true;
            }
        }
        return false;
    }

    /**
     * Traverses the queue in FIFO order and returns a snapshot list of pending requests.
     */
    public List<TranscriptionRequest> getAllPendingRequests() {
        return new ArrayList<>(requestQueue);
    }

    /**
     * Traverses the queue from front to rear and prints all pending requests.
     */
    public void displayQueue() {
        if (requestQueue.isEmpty()) {
            System.out.println("The Transcription Queue is currently EMPTY.");
            return;
        }
        System.out.println("--- Pending Transcription Queue (FIFO Order: Front -> Rear) ---");
        int position = 1;
        for (TranscriptionRequest request : requestQueue) {
            System.out.println(position + ". " + request);
            position++;
        }
        System.out.println("Total Pending in Queue: " + requestQueue.size());
    }
}
