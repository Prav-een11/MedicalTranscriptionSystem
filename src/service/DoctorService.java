package service;

import dao.DoctorDAO;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Doctor;

import java.util.List;

/**
 * Business logic and validation for Doctor management.
 */
public class DoctorService {

    private final DoctorDAO doctorDAO;

    public DoctorService() {
        this.doctorDAO = new DoctorDAO();
    }

    public Doctor addDoctor(String name, String email, String phone,
                            String specialization, String licenseNumber, String department)
            throws ValidationException, DuplicateRecordException, DatabaseOperationException {
        validateDoctorInput(name, email, phone, specialization, licenseNumber, department);

        if (doctorDAO.existsByEmailOrLicense(email.trim(), licenseNumber.trim(), null)) {
            throw new DuplicateRecordException(
                    "A doctor with this email or medical license number already exists.");
        }

        Doctor doctor = new Doctor(
                name.trim(),
                email.trim(),
                phone.trim(),
                specialization.trim(),
                licenseNumber.trim(),
                department.trim()
        );
        doctorDAO.addDoctor(doctor);
        return doctor;
    }

    public List<Doctor> getAllDoctors() throws DatabaseOperationException {
        return doctorDAO.getAllDoctors();
    }

    public Doctor getDoctorById(int doctorId)
            throws ResourceNotFoundException, DatabaseOperationException {
        Doctor doctor = doctorDAO.getDoctorById(doctorId);
        if (doctor == null) {
            throw new ResourceNotFoundException("Doctor not found with ID: " + doctorId);
        }
        return doctor;
    }

    public void updateDoctor(int doctorId, String name, String email, String phone,
                             String specialization, String licenseNumber, String department)
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        getDoctorById(doctorId);
        validateDoctorInput(name, email, phone, specialization, licenseNumber, department);

        if (doctorDAO.existsByEmailOrLicense(email.trim(), licenseNumber.trim(), doctorId)) {
            throw new DuplicateRecordException(
                    "Another doctor already uses this email or license number.");
        }

        Doctor updated = new Doctor(
                doctorId,
                name.trim(),
                email.trim(),
                phone.trim(),
                specialization.trim(),
                licenseNumber.trim(),
                department.trim()
        );
        if (!doctorDAO.updateDoctor(updated)) {
            throw new ResourceNotFoundException("Unable to update doctor with ID: " + doctorId);
        }
    }

    public void deleteDoctor(int doctorId)
            throws ResourceNotFoundException, DatabaseOperationException {
        getDoctorById(doctorId);
        if (!doctorDAO.deleteDoctor(doctorId)) {
            throw new ResourceNotFoundException("Doctor not found with ID: " + doctorId);
        }
    }

    private void validateDoctorInput(String name, String email, String phone,
                                     String specialization, String licenseNumber, String department)
            throws ValidationException {
        if (isBlank(name)) {
            throw new ValidationException("Doctor name cannot be empty.");
        }
        if (isBlank(email) || !email.contains("@")) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (isBlank(phone) || phone.trim().length() < 7) {
            throw new ValidationException("Please enter a valid phone number.");
        }
        if (isBlank(specialization)) {
            throw new ValidationException("Specialization cannot be empty.");
        }
        if (isBlank(licenseNumber)) {
            throw new ValidationException("License number cannot be empty.");
        }
        if (isBlank(department)) {
            throw new ValidationException("Department cannot be empty.");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
