package service;

import dao.AudioFileDAO;
import dao.DoctorDAO;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.AudioFile;
import model.Doctor;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Business logic for registering, searching, and updating audio file metadata.
 */
public class AudioFileService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "SUBMITTED", "QUEUED", "IN_PROGRESS", "COMPLETED", "CANCELLED"
    );

    private final AudioFileDAO audioFileDAO;
    private final DoctorDAO doctorDAO;

    public AudioFileService() {
        this.audioFileDAO = new AudioFileDAO();
        this.doctorDAO = new DoctorDAO();
    }

    public AudioFile registerAudioFile(int doctorId, String fileName, String filePath,
                                       int durationSeconds, LocalDate recordedDate, String notes)
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        Doctor doctor = doctorDAO.getDoctorById(doctorId);
        if (doctor == null) {
            throw new ResourceNotFoundException("Cannot register audio file. Doctor not found with ID: " + doctorId);
        }
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new ValidationException("Audio file name cannot be empty.");
        }
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new ValidationException("Audio file path cannot be empty.");
        }
        if (durationSeconds < 0) {
            throw new ValidationException("Duration in seconds cannot be negative.");
        }
        if (recordedDate == null) {
            throw new ValidationException("Recorded date is required.");
        }
        if (audioFileDAO.existsByFileNameAndDoctor(fileName.trim(), doctorId)) {
            throw new DuplicateRecordException(
                    "This doctor has already submitted an audio file named '" + fileName.trim() + "'.");
        }

        AudioFile audioFile = new AudioFile(
                doctorId,
                fileName.trim(),
                filePath.trim(),
                durationSeconds,
                recordedDate,
                "SUBMITTED",
                notes == null ? "" : notes.trim()
        );
        audioFile.setDoctorName(doctor.getName());
        audioFileDAO.addAudioFile(audioFile);
        return audioFile;
    }

    public List<AudioFile> getAllAudioFiles() throws DatabaseOperationException {
        return audioFileDAO.getAllAudioFiles();
    }

    /**
     * Overloaded search by Audio ID.
     */
    public AudioFile searchAudioFiles(int audioId)
            throws ResourceNotFoundException, DatabaseOperationException {
        AudioFile audioFile = audioFileDAO.getAudioFileById(audioId);
        if (audioFile == null) {
            throw new ResourceNotFoundException("Audio file not found with ID: " + audioId);
        }
        return audioFile;
    }

    /**
     * Overloaded search by keyword (filename, doctor name, or status).
     */
    public List<AudioFile> searchAudioFiles(String keyword)
            throws ValidationException, DatabaseOperationException {
        if (keyword == null || keyword.trim().isEmpty()) {
            throw new ValidationException("Search keyword cannot be empty.");
        }
        return audioFileDAO.searchAudioFiles(keyword.trim());
    }

    public List<AudioFile> getAudioFilesByDoctorId(int doctorId)
            throws ResourceNotFoundException, DatabaseOperationException {
        if (doctorDAO.getDoctorById(doctorId) == null) {
            throw new ResourceNotFoundException("Doctor not found with ID: " + doctorId);
        }
        return audioFileDAO.getAudioFilesByDoctorId(doctorId);
    }

    public void updateAudioFileStatus(int audioId, String status)
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        searchAudioFiles(audioId);
        if (status == null || !VALID_STATUSES.contains(status.trim().toUpperCase())) {
            throw new ValidationException(
                    "Invalid status. Allowed values: SUBMITTED, QUEUED, IN_PROGRESS, COMPLETED, CANCELLED");
        }
        if (!audioFileDAO.updateAudioFileStatus(audioId, status.trim().toUpperCase())) {
            throw new ResourceNotFoundException("Audio file not found with ID: " + audioId);
        }
    }
}
