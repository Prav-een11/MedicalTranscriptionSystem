package service;

import dao.AudioFileDAO;
import dao.DoctorDAO;
import dao.TranscriptionRequestDAO;
import dao.TranscriptionistDAO;
import datastructures.QueueManager;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.EmptyQueueException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.AudioFile;
import model.TranscriptionRequest;
import model.Transcriptionist;

import java.util.List;
import java.util.Set;

/**
 * Coordinates FIFO Queue operations in QueueManager with MySQL persistence.
 */
public class TranscriptionQueueService {

    private static final Set<String> VALID_PRIORITIES = Set.of("NORMAL", "HIGH", "URGENT");

    private final QueueManager queueManager;
    private final TranscriptionRequestDAO requestDAO;
    private final AudioFileDAO audioFileDAO;
    private final DoctorDAO doctorDAO;
    private final TranscriptionistDAO transcriptionistDAO;

    public TranscriptionQueueService() {
        this.queueManager = new QueueManager();
        this.requestDAO = new TranscriptionRequestDAO();
        this.audioFileDAO = new AudioFileDAO();
        this.doctorDAO = new DoctorDAO();
        this.transcriptionistDAO = new TranscriptionistDAO();
    }

    /**
     * Loads all PENDING requests from MySQL in FIFO order into the in-memory Java Queue.
     */
    public void syncQueueFromDatabase() throws DatabaseOperationException {
        List<TranscriptionRequest> pending = requestDAO.getPendingRequestsFIFO();
        queueManager.loadPendingRequests(pending);
    }

    /**
     * Enqueues a new transcription request for an existing audio file and persists it to MySQL.
     */
    public TranscriptionRequest enqueueRequest(int audioId, String priority, String notes)
            throws ResourceNotFoundException, DuplicateRecordException, ValidationException, DatabaseOperationException {
        System.out.println("[QueueService] enqueueRequest invoked for audio_id=" + audioId + ", priority=" + priority);
        AudioFile audioFile = audioFileDAO.getAudioFileById(audioId);
        if (audioFile == null) {
            throw new ResourceNotFoundException("Audio file not found with ID: " + audioId);
        }
        System.out.println("[QueueService] Loaded AudioFile: id=" + audioFile.getAudioId()
                + ", doctor_id=" + audioFile.getDoctorId() + ", status=" + audioFile.getStatus());

        if (doctorDAO.getDoctorById(audioFile.getDoctorId()) == null) {
            throw new ResourceNotFoundException(
                    "Audio file ID " + audioId + " is not linked to a valid Doctor (Doctor ID: "
                            + audioFile.getDoctorId() + ").");
        }

        String status = audioFile.getStatus() == null ? "" : audioFile.getStatus().trim().toUpperCase();
        if ("COMPLETED".equals(status)) {
            throw new ValidationException(
                    "Audio file '" + audioFile.getFileName() + "' (ID: " + audioId + ") is already COMPLETED.");
        }
        if ("CANCELLED".equals(status)) {
            throw new ValidationException(
                    "Audio file '" + audioFile.getFileName() + "' (ID: " + audioId + ") is CANCELLED and cannot be queued.");
        }
        if (requestDAO.hasActiveRequestForAudio(audioId) || queueManager.containsAudioId(audioId)) {
            throw new DuplicateRecordException(
                    "Audio file '" + audioFile.getFileName() + "' (ID: " + audioId
                            + ") already has an active transcription request in the queue.");
        }
        if (!"SUBMITTED".equals(status)) {
            throw new ValidationException(
                    "Only SUBMITTED audio files can be sent to the queue. Current status: " + status);
        }

        String normalizedPriority = (priority == null || priority.trim().isEmpty())
                ? "NORMAL"
                : priority.trim().toUpperCase();
        if (!VALID_PRIORITIES.contains(normalizedPriority)) {
            throw new ValidationException("Invalid priority. Allowed values: NORMAL, HIGH, URGENT");
        }

        TranscriptionRequest request = new TranscriptionRequest(
                audioId,
                audioFile.getDoctorId(),
                normalizedPriority,
                notes == null ? "" : notes.trim()
        );
        int requestId = requestDAO.createPendingRequestAndQueueAudio(request);

        TranscriptionRequest saved = requestDAO.getRequestById(requestId);
        if (saved == null) {
            saved = request;
            saved.setAudioFileName(audioFile.getFileName());
            saved.setDoctorName(audioFile.getDoctorName());
        }
        queueManager.enqueue(saved);
        System.out.println("[QueueService] Enqueued request_id=" + saved.getRequestId()
                + " into FIFO QueueManager. Queue size=" + queueManager.size());
        return saved;
    }

    /**
     * Peek operation: returns the oldest pending request without removing it.
     */
    public TranscriptionRequest peekNextRequest() throws EmptyQueueException {
        return queueManager.peek();
    }

    /**
     * Dequeue operation: removes the oldest request from the front of the FIFO Queue
     * and assigns it to an available transcriptionist in MySQL.
     */
    public TranscriptionRequest dequeueAndProcessNext(int transcriptionistId, boolean markCompletedDirectly)
            throws EmptyQueueException, ResourceNotFoundException, ValidationException, DatabaseOperationException {
        if (queueManager.isEmpty()) {
            throw new EmptyQueueException("Cannot dequeue: the Transcription Queue is currently empty.");
        }

        Transcriptionist transcriptionist = transcriptionistDAO.getTranscriptionistById(transcriptionistId);
        if (transcriptionist == null) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + transcriptionistId);
        }
        if (!transcriptionist.isAvailable()) {
            throw new ValidationException(
                    "Transcriptionist " + transcriptionist.getName() + " is currently "
                            + transcriptionist.getAvailabilityStatus() + " and cannot accept a new request.");
        }

        // Remove the oldest request in FIFO order
        TranscriptionRequest dequeued = queueManager.dequeue();
        String nextStatus = markCompletedDirectly ? "COMPLETED" : "IN_PROGRESS";

        requestDAO.updateRequestProgress(dequeued.getRequestId(), transcriptionistId, nextStatus);
        audioFileDAO.updateAudioFileStatus(dequeued.getAudioId(), nextStatus);
        transcriptionistDAO.updateAvailability(transcriptionistId, markCompletedDirectly ? "AVAILABLE" : "BUSY");

        TranscriptionRequest updated = requestDAO.getRequestById(dequeued.getRequestId());
        return updated != null ? updated : dequeued;
    }

    /**
     * Assigns a transcriptionist to a specific PENDING request and keeps the FIFO queue synced.
     */
    public TranscriptionRequest assignRequestToTranscriptionist(int requestId, int transcriptionistId)
            throws ResourceNotFoundException, ValidationException, DatabaseOperationException {
        TranscriptionRequest request = requestDAO.getRequestById(requestId);
        if (request == null) {
            throw new ResourceNotFoundException("Transcription request not found with ID: " + requestId);
        }
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ValidationException("Only PENDING requests can be assigned. Current status: " + request.getStatus());
        }

        Transcriptionist transcriptionist = transcriptionistDAO.getTranscriptionistById(transcriptionistId);
        if (transcriptionist == null) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + transcriptionistId);
        }
        if (!transcriptionist.isAvailable()) {
            throw new ValidationException(
                    "Transcriptionist " + transcriptionist.getName() + " is currently "
                            + transcriptionist.getAvailabilityStatus() + ".");
        }

        requestDAO.updateRequestProgress(requestId, transcriptionistId, "IN_PROGRESS");
        audioFileDAO.updateAudioFileStatus(request.getAudioId(), "IN_PROGRESS");
        transcriptionistDAO.updateAvailability(transcriptionistId, "BUSY");
        syncQueueFromDatabase();

        return requestDAO.getRequestById(requestId);
    }

    public boolean isQueueEmpty() {
        return queueManager.isEmpty();
    }

    public int getQueueSize() {
        return queueManager.size();
    }

    public List<TranscriptionRequest> getPendingQueueSnapshot() {
        return queueManager.getAllPendingRequests();
    }

    public void displayQueue() {
        queueManager.displayQueue();
    }

    public List<TranscriptionRequest> getAllRequests() throws DatabaseOperationException {
        return requestDAO.getAllRequests();
    }

    public List<TranscriptionRequest> getInProgressRequests() throws DatabaseOperationException {
        return requestDAO.getRequestsByStatus("IN_PROGRESS");
    }

    public List<TranscriptionRequest> getRequestsByStatus(String status) throws DatabaseOperationException {
        return requestDAO.getRequestsByStatus(status);
    }

    public TranscriptionRequest getRequestById(int requestId)
            throws ResourceNotFoundException, DatabaseOperationException {
        TranscriptionRequest req = requestDAO.getRequestById(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Transcription request not found with ID: " + requestId);
        }
        return req;
    }
}
