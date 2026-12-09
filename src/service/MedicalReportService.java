package service;

import dao.AudioFileDAO;
import dao.DoctorDAO;
import dao.MedicalReportDAO;
import dao.TranscriptionRequestDAO;
import dao.TranscriptionistDAO;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.AudioFile;
import model.MedicalReport;
import model.TranscriptionRequest;

import java.time.LocalDate;
import java.util.List;

/**
 * Business logic for creating, viewing, searching, updating, and deleting medical reports.
 */
public class MedicalReportService {

    private final MedicalReportDAO reportDAO;
    private final TranscriptionRequestDAO requestDAO;
    private final AudioFileDAO audioFileDAO;
    private final DoctorDAO doctorDAO;
    private final TranscriptionistDAO transcriptionistDAO;

    public MedicalReportService() {
        this.reportDAO = new MedicalReportDAO();
        this.requestDAO = new TranscriptionRequestDAO();
        this.audioFileDAO = new AudioFileDAO();
        this.doctorDAO = new DoctorDAO();
        this.transcriptionistDAO = new TranscriptionistDAO();
    }

    /**
     * Creates a Medical Report from a Transcription Request (recommended workflow).
     * Automatically marks the request and audio file COMPLETED and frees the transcriptionist.
     */
    public MedicalReport createReportForRequest(int requestId, String patientName, int patientAge,
                                                String patientGender, String diagnosisSummary,
                                                String transcriptionContent, LocalDate reportDate)
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        TranscriptionRequest request = requestDAO.getRequestById(requestId);
        if (request == null) {
            throw new ResourceNotFoundException("Transcription request not found with ID: " + requestId);
        }
        if (reportDAO.existsByRequestId(requestId)) {
            throw new DuplicateRecordException("A medical report already exists for Request ID: " + requestId);
        }

        validateReportInput(patientName, patientAge, patientGender, diagnosisSummary, transcriptionContent, reportDate);

        MedicalReport report = new MedicalReport(
                requestId,
                request.getAudioId(),
                request.getDoctorId(),
                request.getTranscriptionistId(),
                patientName.trim(),
                patientAge,
                patientGender.trim(),
                diagnosisSummary.trim(),
                transcriptionContent.trim(),
                reportDate
        );
        int reportId = reportDAO.addReport(report);

        // Ensure MySQL statuses reflect completion and transcriptionist returns to AVAILABLE
        requestDAO.updateRequestProgress(requestId, request.getTranscriptionistId(), "COMPLETED");
        audioFileDAO.updateAudioFileStatus(request.getAudioId(), "COMPLETED");
        if (request.getTranscriptionistId() != null) {
            transcriptionistDAO.updateAvailability(request.getTranscriptionistId(), "AVAILABLE");
        }

        MedicalReport saved = reportDAO.getReportById(reportId);
        return saved != null ? saved : report;
    }

    /**
     * Creates a Medical Report directly from an Audio File ID (if not tied to a queue request).
     */
    public MedicalReport createReportForAudio(int audioId, Integer transcriptionistId,
                                              String patientName, int patientAge, String patientGender,
                                              String diagnosisSummary, String transcriptionContent,
                                              LocalDate reportDate)
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        AudioFile audio = audioFileDAO.getAudioFileById(audioId);
        if (audio == null) {
            throw new ResourceNotFoundException("Audio file not found with ID: " + audioId);
        }
        if (doctorDAO.getDoctorById(audio.getDoctorId()) == null) {
            throw new ResourceNotFoundException("Doctor not found with ID: " + audio.getDoctorId());
        }
        if (transcriptionistId != null && transcriptionistDAO.getTranscriptionistById(transcriptionistId) == null) {
            throw new ResourceNotFoundException("Transcriptionist not found with ID: " + transcriptionistId);
        }

        validateReportInput(patientName, patientAge, patientGender, diagnosisSummary, transcriptionContent, reportDate);

        MedicalReport report = new MedicalReport(
                null,
                audioId,
                audio.getDoctorId(),
                transcriptionistId,
                patientName.trim(),
                patientAge,
                patientGender.trim(),
                diagnosisSummary.trim(),
                transcriptionContent.trim(),
                reportDate
        );
        int reportId = reportDAO.addReport(report);
        audioFileDAO.updateAudioFileStatus(audioId, "COMPLETED");

        MedicalReport saved = reportDAO.getReportById(reportId);
        return saved != null ? saved : report;
    }

    public List<MedicalReport> getAllReports() throws DatabaseOperationException {
        return reportDAO.getAllReports();
    }

    public MedicalReport getReportById(int reportId)
            throws ResourceNotFoundException, DatabaseOperationException {
        MedicalReport report = reportDAO.getReportById(reportId);
        if (report == null) {
            throw new ResourceNotFoundException("Medical report not found with ID: " + reportId);
        }
        return report;
    }

    public void updateReportContent(int reportId, String diagnosisSummary, String transcriptionContent)
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        getReportById(reportId);
        if (diagnosisSummary == null || diagnosisSummary.trim().isEmpty()) {
            throw new ValidationException("Diagnosis summary cannot be empty.");
        }
        if (transcriptionContent == null || transcriptionContent.trim().isEmpty()) {
            throw new ValidationException("Transcription content cannot be empty.");
        }
        if (!reportDAO.updateReportContent(reportId, diagnosisSummary.trim(), transcriptionContent.trim())) {
            throw new ResourceNotFoundException("Medical report not found with ID: " + reportId);
        }
    }

    public void deleteReport(int reportId)
            throws ResourceNotFoundException, DatabaseOperationException {
        getReportById(reportId);
        if (!reportDAO.deleteReport(reportId)) {
            throw new ResourceNotFoundException("Medical report not found with ID: " + reportId);
        }
    }

    private void validateReportInput(String patientName, int patientAge, String patientGender,
                                     String diagnosisSummary, String transcriptionContent, LocalDate reportDate)
            throws ValidationException {
        if (patientName == null || patientName.trim().isEmpty()) {
            throw new ValidationException("Patient name cannot be empty.");
        }
        if (patientAge <= 0 || patientAge > 150) {
            throw new ValidationException("Patient age must be between 1 and 150.");
        }
        if (patientGender == null || patientGender.trim().isEmpty()) {
            throw new ValidationException("Patient gender cannot be empty.");
        }
        if (diagnosisSummary == null || diagnosisSummary.trim().isEmpty()) {
            throw new ValidationException("Diagnosis summary cannot be empty.");
        }
        if (transcriptionContent == null || transcriptionContent.trim().isEmpty()) {
            throw new ValidationException("Transcription content cannot be empty.");
        }
        if (reportDate == null) {
            throw new ValidationException("Report date is required.");
        }
    }
}
