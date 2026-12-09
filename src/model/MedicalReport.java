package model;

import java.time.LocalDate;

/**
 * Represents a completed Medical Transcription Report stored in MySQL.
 */
public class MedicalReport {

    private int reportId;
    private Integer requestId;
    private int audioId;
    private int doctorId;
    private Integer transcriptionistId;
    private String doctorName;
    private String transcriptionistName;
    private String audioFileName;
    private String patientName;
    private int patientAge;
    private String patientGender;
    private String diagnosisSummary;
    private String transcriptionContent;
    private LocalDate reportDate;

    public MedicalReport() {
    }

    public MedicalReport(Integer requestId, int audioId, int doctorId, Integer transcriptionistId,
                         String patientName, int patientAge, String patientGender,
                         String diagnosisSummary, String transcriptionContent, LocalDate reportDate) {
        this.requestId = requestId;
        this.audioId = audioId;
        this.doctorId = doctorId;
        this.transcriptionistId = transcriptionistId;
        this.patientName = patientName;
        this.patientAge = patientAge;
        this.patientGender = patientGender;
        this.diagnosisSummary = diagnosisSummary;
        this.transcriptionContent = transcriptionContent;
        this.reportDate = reportDate;
    }

    public MedicalReport(int reportId, Integer requestId, int audioId, int doctorId, Integer transcriptionistId,
                         String doctorName, String transcriptionistName, String audioFileName,
                         String patientName, int patientAge, String patientGender,
                         String diagnosisSummary, String transcriptionContent, LocalDate reportDate) {
        this(requestId, audioId, doctorId, transcriptionistId, patientName, patientAge,
                patientGender, diagnosisSummary, transcriptionContent, reportDate);
        this.reportId = reportId;
        this.doctorName = doctorName;
        this.transcriptionistName = transcriptionistName;
        this.audioFileName = audioFileName;
    }

    public int getReportId() {
        return reportId;
    }

    public void setReportId(int reportId) {
        this.reportId = reportId;
    }

    public Integer getRequestId() {
        return requestId;
    }

    public void setRequestId(Integer requestId) {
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

    public String getAudioFileName() {
        return audioFileName;
    }

    public void setAudioFileName(String audioFileName) {
        this.audioFileName = audioFileName;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public int getPatientAge() {
        return patientAge;
    }

    public void setPatientAge(int patientAge) {
        this.patientAge = patientAge;
    }

    public String getPatientGender() {
        return patientGender;
    }

    public void setPatientGender(String patientGender) {
        this.patientGender = patientGender;
    }

    public String getDiagnosisSummary() {
        return diagnosisSummary;
    }

    public void setDiagnosisSummary(String diagnosisSummary) {
        this.diagnosisSummary = diagnosisSummary;
    }

    public String getTranscriptionContent() {
        return transcriptionContent;
    }

    public void setTranscriptionContent(String transcriptionContent) {
        this.transcriptionContent = transcriptionContent;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public String displayFullReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("------------------------------------------------------------\n");
        sb.append("MEDICAL TRANSCRIPTION REPORT #").append(reportId).append("\n");
        sb.append("------------------------------------------------------------\n");
        sb.append("Report Date      : ").append(reportDate).append("\n");
        sb.append("Patient          : ").append(patientName)
                .append(" (Age: ").append(patientAge).append(", Gender: ").append(patientGender).append(")\n");
        sb.append("Doctor           : ").append(doctorName != null ? doctorName : "ID " + doctorId).append("\n");
        sb.append("Transcriptionist : ").append(transcriptionistName != null ? transcriptionistName :
                (transcriptionistId != null ? "ID " + transcriptionistId : "N/A")).append("\n");
        sb.append("Audio File       : ").append(audioFileName != null ? audioFileName : "Audio ID " + audioId).append("\n");
        if (requestId != null) {
            sb.append("Request ID       : ").append(requestId).append("\n");
        }
        sb.append("Diagnosis Summary: ").append(diagnosisSummary).append("\n");
        sb.append("Transcription    :\n").append(transcriptionContent).append("\n");
        sb.append("------------------------------------------------------------");
        return sb.toString();
    }

    @Override
    public String toString() {
        return String.format(
                "Report ID: %d | Patient: %s (%d/%s) | Doctor: %s | Date: %s | Diagnosis: %s",
                reportId, patientName, patientAge, patientGender,
                doctorName != null ? doctorName : "Doc ID " + doctorId,
                reportDate, diagnosisSummary);
    }
}
