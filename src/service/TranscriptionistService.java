package service;

import dao.TranscriptionistDAO;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Transcriptionist;

import java.util.List;
import java.util.Set;

/**
 * Business logic for Transcriptionist management and availability tracking.
 */
public class TranscriptionistService {

    private static final Set<String> VALID_AVAILABILITY = Set.of("AVAILABLE", "BUSY", "ON_LEAVE");

    private final TranscriptionistDAO transcriptionistDAO;

    public TranscriptionistService() {
        this.transcriptionistDAO = new TranscriptionistDAO();
    }

    public Transcriptionist addTranscriptionist(String name, String email, String phone,
                                                String employeeCode, String specialtyArea, String availabilityStatus)
            throws ValidationException, DuplicateRecordException, DatabaseOperationException {
        String normalizedStatus = normalizeAvailability(availabilityStatus);
        validateInput(name, email, phone, employeeCode, specialtyArea);

        if (transcriptionistDAO.existsByEmailOrCode(email.trim(), employeeCode.trim(), null)) {
            throw new DuplicateRecordException(
                    "A transcriptionist with this email or employee code already exists.");
        }

        Transcriptionist transcriptionist = new Transcriptionist(
                name.trim(),
                email.trim(),
                phone.trim(),
                employeeCode.trim(),
                specialtyArea.trim(),
                normalizedStatus
        );
        transcriptionistDAO.addTranscriptionist(transcriptionist);
        return transcriptionist;
    }

    public List<Transcriptionist> getAllTranscriptionists() throws DatabaseOperationException {
        return transcriptionistDAO.getAllTranscriptionists();
    }

    public List<Transcriptionist> getAvailableTranscriptionists() throws DatabaseOperationException {
        return transcriptionistDAO.getAvailableTranscriptionists();
    }

    public Transcriptionist getTranscriptionistById(int id)
            throws ResourceNotFoundException, DatabaseOperationException {
        Transcriptionist t = transcriptionistDAO.getTranscriptionistById(id);
        if (t == null) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + id);
        }
        return t;
    }

    public void updateTranscriptionist(int id, String name, String email, String phone,
                                       String employeeCode, String specialtyArea, String availabilityStatus)
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        getTranscriptionistById(id);
        String normalizedStatus = normalizeAvailability(availabilityStatus);
        validateInput(name, email, phone, employeeCode, specialtyArea);

        if (transcriptionistDAO.existsByEmailOrCode(email.trim(), employeeCode.trim(), id)) {
            throw new DuplicateRecordException(
                    "Another transcriptionist already uses this email or employee code.");
        }

        Transcriptionist updated = new Transcriptionist(
                id,
                name.trim(),
                email.trim(),
                phone.trim(),
                employeeCode.trim(),
                specialtyArea.trim(),
                normalizedStatus
        );
        if (!transcriptionistDAO.updateTranscriptionist(updated)) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + id);
        }
    }

    public void updateAvailability(int id, String availabilityStatus)
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        getTranscriptionistById(id);
        String normalized = normalizeAvailability(availabilityStatus);
        if (!transcriptionistDAO.updateAvailability(id, normalized)) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + id);
        }
    }

    public void deleteTranscriptionist(int id)
            throws ResourceNotFoundException, DatabaseOperationException {
        getTranscriptionistById(id);
        if (!transcriptionistDAO.deleteTranscriptionist(id)) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + id);
        }
    }

    private String normalizeAvailability(String status) throws ValidationException {
        if (status == null || status.trim().isEmpty()) {
            return "AVAILABLE";
        }
        String upper = status.trim().toUpperCase();
        if (!VALID_AVAILABILITY.contains(upper)) {
            throw new ValidationException("Invalid availability status. Allowed: AVAILABLE, BUSY, ON_LEAVE");
        }
        return upper;
    }

    private void validateInput(String name, String email, String phone,
                               String employeeCode, String specialtyArea) throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException("Transcriptionist name cannot be empty.");
        }
        if (email == null || !email.contains("@")) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (phone == null || phone.trim().length() < 7) {
            throw new ValidationException("Please enter a valid phone number.");
        }
        if (employeeCode == null || employeeCode.trim().isEmpty()) {
            throw new ValidationException("Employee code cannot be empty.");
        }
        if (specialtyArea == null || specialtyArea.trim().isEmpty()) {
            throw new ValidationException("Specialty area cannot be empty.");
        }
    }
}
