package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.Transcriptionist;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD and availability operations on the transcriptionists table.
 */
public class TranscriptionistDAO {

    public int addTranscriptionist(Transcriptionist transcriptionist) throws DatabaseOperationException {
        String sql = "INSERT INTO transcriptionists (name, email, phone, employee_code, specialty_area, availability_status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, transcriptionist.getName());
            ps.setString(2, transcriptionist.getEmail());
            ps.setString(3, transcriptionist.getPhone());
            ps.setString(4, transcriptionist.getEmployeeCode());
            ps.setString(5, transcriptionist.getSpecialtyArea());
            ps.setString(6, transcriptionist.getAvailabilityStatus());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    transcriptionist.setTranscriptionistId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to add transcriptionist: " + e.getMessage(), e);
        }
    }

    public List<Transcriptionist> getAllTranscriptionists() throws DatabaseOperationException {
        String sql = "SELECT transcriptionist_id, name, email, phone, employee_code, specialty_area, availability_status "
                + "FROM transcriptionists ORDER BY transcriptionist_id ASC";
        List<Transcriptionist> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to fetch transcriptionists: " + e.getMessage(), e);
        }
    }

    public List<Transcriptionist> getAvailableTranscriptionists() throws DatabaseOperationException {
        String sql = "SELECT transcriptionist_id, name, email, phone, employee_code, specialty_area, availability_status "
                + "FROM transcriptionists WHERE availability_status = 'AVAILABLE' ORDER BY transcriptionist_id ASC";
        List<Transcriptionist> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to fetch available transcriptionists: " + e.getMessage(), e);
        }
    }

    public Transcriptionist getTranscriptionistById(int transcriptionistId) throws DatabaseOperationException {
        String sql = "SELECT transcriptionist_id, name, email, phone, employee_code, specialty_area, availability_status "
                + "FROM transcriptionists WHERE transcriptionist_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transcriptionistId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to find transcriptionist: " + e.getMessage(), e);
        }
    }

    public boolean existsByEmailOrCode(String email, String employeeCode, Integer excludeId)
            throws DatabaseOperationException {
        String sql = excludeId == null
                ? "SELECT COUNT(*) FROM transcriptionists WHERE LOWER(email) = LOWER(?) OR LOWER(employee_code) = LOWER(?)"
                : "SELECT COUNT(*) FROM transcriptionists WHERE (LOWER(email) = LOWER(?) OR LOWER(employee_code) = LOWER(?)) "
                  + "AND transcriptionist_id <> ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, employeeCode);
            if (excludeId != null) {
                ps.setInt(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to check duplicate transcriptionist: " + e.getMessage(), e);
        }
    }

    public boolean updateTranscriptionist(Transcriptionist t) throws DatabaseOperationException {
        String sql = "UPDATE transcriptionists SET name = ?, email = ?, phone = ?, employee_code = ?, "
                + "specialty_area = ?, availability_status = ? WHERE transcriptionist_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, t.getName());
            ps.setString(2, t.getEmail());
            ps.setString(3, t.getPhone());
            ps.setString(4, t.getEmployeeCode());
            ps.setString(5, t.getSpecialtyArea());
            ps.setString(6, t.getAvailabilityStatus());
            ps.setInt(7, t.getTranscriptionistId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update transcriptionist: " + e.getMessage(), e);
        }
    }

    public boolean updateAvailability(int transcriptionistId, String availabilityStatus)
            throws DatabaseOperationException {
        String sql = "UPDATE transcriptionists SET availability_status = ? WHERE transcriptionist_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, availabilityStatus);
            ps.setInt(2, transcriptionistId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update transcriptionist availability: " + e.getMessage(), e);
        }
    }

    public boolean deleteTranscriptionist(int transcriptionistId) throws DatabaseOperationException {
        String sql = "DELETE FROM transcriptionists WHERE transcriptionist_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transcriptionistId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to delete transcriptionist: " + e.getMessage(), e);
        }
    }

    private Transcriptionist mapRow(ResultSet rs) throws SQLException {
        return new Transcriptionist(
                rs.getInt("transcriptionist_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("employee_code"),
                rs.getString("specialty_area"),
                rs.getString("availability_status")
        );
    }
}
