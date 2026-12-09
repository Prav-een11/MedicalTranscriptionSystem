package model;

import java.sql.Timestamp;

/**
 * Represents a transcription request placed in the FIFO Queue and persisted in MySQL.
 */
public class TranscriptionRequest {

    private int requestId;
    private int audioId;
    private int doctorId;
    private Integer transcriptionistId;
    private String audioFileName;
    private String doctorName;
    private String transcriptionistName;
    private String priority;
    private String requestNotes;
    private String status; // PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    private Timestamp requestedAt;
    private Timestamp completedAt;

    public TranscriptionRequest() {
        this.priority = "NORMAL";
        this.status = "PENDING";
    }

    public TranscriptionRequest(int audioId, int doctorId, String priority, String requestNotes) {
        this();
        this.audioId = audioId;
        this.doctorId = doctorId;
        this.priority = priority;
        this.requestNotes = requestNotes;
    }

    public TranscriptionRequest(int requestId, int audioId, int doctorId, Integer transcriptionistId,
                                String audioFileName, String doctorName, String transcriptionistName,
                                String priority, String requestNotes, String status,
                                Timestamp requestedAt, Timestamp completedAt) {
        this.requestId = requestId;
        this.audioId = audioId;
        this.doctorId = doctorId;
        this.transcriptionistId = transcriptionistId;
        this.audioFileName = audioFileName;
        this.doctorName = doctorName;
        this.transcriptionistName = transcriptionistName;
        this.priority = priority;
        this.requestNotes = requestNotes;
        this.status = status;
        this.requestedAt = requestedAt;
        this.completedAt = completedAt;
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getAudioId() {
        return audioId;
    }

    public void setAudioId(int audioId) {
        this.audioId = audioId;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public Integer getTranscriptionistId() {
        return transcriptionistId;
    }

    public void setTranscriptionistId(Integer transcriptionistId) {
        this.transcriptionistId = transcriptionistId;
    }

    public String getAudioFileName() {
        return audioFileName;
    }

    public void setAudioFileName(String audioFileName) {
        this.audioFileName = audioFileName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getTranscriptionistName() {
        return transcriptionistName;
    }

    public void setTranscriptionistName(String transcriptionistName) {
        this.transcriptionistName = transcriptionistName;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getRequestNotes() {
        return requestNotes;
    }

    public void setRequestNotes(String requestNotes) {
        this.requestNotes = requestNotes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(Timestamp requestedAt) {
        this.requestedAt = requestedAt;
    }

    public Timestamp getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Timestamp completedAt) {
        this.completedAt = completedAt;
    }

    @Override
    public String toString() {
        String audioLabel = audioFileName != null ? audioFileName + " (Audio ID: " + audioId + ")" : "Audio ID: " + audioId;
        String docLabel = doctorName != null ? doctorName + " (Doc ID: " + doctorId + ")" : "Doc ID: " + doctorId;
        String transLabel = transcriptionistName != null
                ? transcriptionistName + " (ID: " + transcriptionistId + ")"
                : (transcriptionistId != null ? "Trans ID: " + transcriptionistId : "Unassigned");
        return String.format(
                "Request ID: %d | Audio: %s | Doctor: %s | Assigned To: %s | Priority: %s | Status: %s | Requested At: %s | Notes: %s",
                requestId, audioLabel, docLabel, transLabel, priority, status,
                requestedAt == null ? "Now" : requestedAt.toString(),
                requestNotes == null ? "-" : requestNotes);
    }
}
