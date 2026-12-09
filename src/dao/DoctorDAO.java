package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.Doctor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD operations on the doctors table.
 */
public class DoctorDAO {

    public int addDoctor(Doctor doctor) throws DatabaseOperationException {
        String sql = "INSERT INTO doctors (name, email, phone, specialization, license_number, department) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, doctor.getName());
            ps.setString(2, doctor.getEmail());
            ps.setString(3, doctor.getPhone());
            ps.setString(4, doctor.getSpecialization());
            ps.setString(5, doctor.getLicenseNumber());
            ps.setString(6, doctor.getDepartment());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    doctor.setDoctorId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to add doctor: " + e.getMessage(), e);
        }
    }

    public List<Doctor> getAllDoctors() throws DatabaseOperationException {
        String sql = "SELECT doctor_id, name, email, phone, specialization, license_number, department "
                + "FROM doctors ORDER BY doctor_id ASC";
        List<Doctor> doctors = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                doctors.add(mapRow(rs));
            }
            return doctors;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to fetch doctors: " + e.getMessage(), e);
        }
    }

    public Doctor getDoctorById(int doctorId) throws DatabaseOperationException {
        String sql = "SELECT doctor_id, name, email, phone, specialization, license_number, department "
                + "FROM doctors WHERE doctor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to search doctor: " + e.getMessage(), e);
        }
    }

    public boolean existsByEmailOrLicense(String email, String licenseNumber, Integer excludeDoctorId)
            throws DatabaseOperationException {
        String sql = excludeDoctorId == null
                ? "SELECT COUNT(*) FROM doctors WHERE LOWER(email) = LOWER(?) OR LOWER(license_number) = LOWER(?)"
                : "SELECT COUNT(*) FROM doctors WHERE (LOWER(email) = LOWER(?) OR LOWER(license_number) = LOWER(?)) AND doctor_id <> ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, licenseNumber);
            if (excludeDoctorId != null) {
                ps.setInt(3, excludeDoctorId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to check duplicate doctor: " + e.getMessage(), e);
        }
    }

    public boolean updateDoctor(Doctor doctor) throws DatabaseOperationException {
        String sql = "UPDATE doctors SET name = ?, email = ?, phone = ?, specialization = ?, "
                + "license_number = ?, department = ? WHERE doctor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, doctor.getName());
            ps.setString(2, doctor.getEmail());
            ps.setString(3, doctor.getPhone());
            ps.setString(4, doctor.getSpecialization());
            ps.setString(5, doctor.getLicenseNumber());
            ps.setString(6, doctor.getDepartment());
            ps.setInt(7, doctor.getDoctorId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update doctor: " + e.getMessage(), e);
        }
    }

    public boolean deleteDoctor(int doctorId) throws DatabaseOperationException {
        String sql = "DELETE FROM doctors WHERE doctor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to delete doctor: " + e.getMessage(), e);
        }
    }

    private Doctor mapRow(ResultSet rs) throws SQLException {
        return new Doctor(
                rs.getInt("doctor_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("specialization"),
                rs.getString("license_number"),
                rs.getString("department")
        );
    }
}
