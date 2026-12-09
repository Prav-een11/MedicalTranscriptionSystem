package model;

/**
 * Represents a medical Transcriptionist who processes queued audio transcription requests.
 * Inherits common user properties from abstract User class.
 */
public class Transcriptionist extends User {

    private String employeeCode;
    private String specialtyArea;
    private String availabilityStatus; // AVAILABLE, BUSY, ON_LEAVE

    public Transcriptionist() {
        super();
        this.availabilityStatus = "AVAILABLE";
    }

    public Transcriptionist(String name, String email, String phone,
                            String employeeCode, String specialtyArea, String availabilityStatus) {
        super(name, email, phone);
        this.employeeCode = employeeCode;
        this.specialtyArea = specialtyArea;
        this.availabilityStatus = availabilityStatus;
    }

    public Transcriptionist(int transcriptionistId, String name, String email, String phone,
                            String employeeCode, String specialtyArea, String availabilityStatus) {
        super(transcriptionistId, name, email, phone);
        this.employeeCode = employeeCode;
        this.specialtyArea = specialtyArea;
        this.availabilityStatus = availabilityStatus;
    }

    public int getTranscriptionistId() {
        return getId();
    }

    public void setTranscriptionistId(int transcriptionistId) {
        setId(transcriptionistId);
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getSpecialtyArea() {
        return specialtyArea;
    }

    public void setSpecialtyArea(String specialtyArea) {
        this.specialtyArea = specialtyArea;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public boolean isAvailable() {
        return "AVAILABLE".equalsIgnoreCase(availabilityStatus);
    }

    @Override
    public String getRole() {
        return "Transcriptionist";
    }

    @Override
    public String displayDetails() {
        return String.format(
                "Transcriptionist ID: %d | Name: %s | Emp Code: %s | Specialty: %s | Status: %s | Email: %s | Phone: %s",
                getId(), getName(), employeeCode, specialtyArea, availabilityStatus, getEmail(), getPhone());
    }

    @Override
    public String toString() {
        return displayDetails();
    }
}
