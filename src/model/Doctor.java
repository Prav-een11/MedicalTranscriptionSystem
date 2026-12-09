package model;

/**
 * Represents a Doctor who submits medical dictation audio files.
 * Inherits common user properties from abstract User class.
 */
public class Doctor extends User {

    private String specialization;
    private String licenseNumber;
    private String department;

    public Doctor() {
        super();
    }

    public Doctor(String name, String email, String phone,
                  String specialization, String licenseNumber, String department) {
        super(name, email, phone);
        this.specialization = specialization;
        this.licenseNumber = licenseNumber;
        this.department = department;
    }

    public Doctor(int doctorId, String name, String email, String phone,
                  String specialization, String licenseNumber, String department) {
        super(doctorId, name, email, phone);
        this.specialization = specialization;
        this.licenseNumber = licenseNumber;
        this.department = department;
    }

    public int getDoctorId() {
        return getId();
    }

    public void setDoctorId(int doctorId) {
        setId(doctorId);
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    @Override
    public String getRole() {
        return "Doctor";
    }

    @Override
    public String displayDetails() {
        return String.format(
                "Doctor ID: %d | Name: %s | Specialization: %s | License: %s | Dept: %s | Email: %s | Phone: %s",
                getId(), getName(), specialization, licenseNumber, department, getEmail(), getPhone());
    }

    @Override
    public String toString() {
        return displayDetails();
    }
}
