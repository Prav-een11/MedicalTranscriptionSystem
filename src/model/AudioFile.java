package model;

import java.time.LocalDate;

/**
 * Represents metadata for a medical dictation audio file submitted by a Doctor.
 */
public class AudioFile {

    private int audioId;
    private int doctorId;
    private String doctorName;
    private String fileName;
    private String filePath;
    private int durationSeconds;
    private LocalDate recordedDate;
    private String status; // SUBMITTED, QUEUED, IN_PROGRESS, COMPLETED, CANCELLED
    private String notes;

    public AudioFile() {
    }

    public AudioFile(int doctorId, String fileName, String filePath,
                     int durationSeconds, LocalDate recordedDate, String status, String notes) {
        this.doctorId = doctorId;
        this.fileName = fileName;
        this.filePath = filePath;
        this.durationSeconds = durationSeconds;
        this.recordedDate = recordedDate;
        this.status = status;
        this.notes = notes;
    }

    public AudioFile(int audioId, int doctorId, String doctorName, String fileName, String filePath,
                     int durationSeconds, LocalDate recordedDate, String status, String notes) {
        this(doctorId, fileName, filePath, durationSeconds, recordedDate, status, notes);
        this.audioId = audioId;
        this.doctorName = doctorName;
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

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    public void setRecordedDate(LocalDate recordedDate) {
        this.recordedDate = recordedDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public String toString() {
        String doctorLabel = (doctorName != null && !doctorName.isBlank())
                ? doctorName + " (ID: " + doctorId + ")"
                : "Doctor ID: " + doctorId;
        return String.format(
                "Audio ID: %d | File: %s | Path: %s | %s | Duration: %ds | Date: %s | Status: %s | Notes: %s",
                audioId, fileName, filePath, doctorLabel, durationSeconds, recordedDate, status,
                notes == null ? "-" : notes);
    }
}
