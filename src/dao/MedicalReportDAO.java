package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.MedicalReport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for medical_reports CRUD operations in MySQL.
 */
public class MedicalReportDAO {

    private static final String BASE_SELECT =
            "SELECT mr.report_id, mr.request_id, mr.audio_id, mr.doctor_id, mr.transcriptionist_id, "
                    + "d.name AS doctor_name, t.name AS transcriptionist_name, af.file_name AS audio_file_name, "
                    + "mr.patient_name, mr.patient_age, mr.patient_gender, "
                    + "mr.diagnosis_summary, mr.transcription_content, mr.report_date "
                    + "FROM medical_reports mr "
                    + "JOIN doctors d ON mr.doctor_id = d.doctor_id "
                    + "JOIN audio_files af ON mr.audio_id = af.audio_id "
                    + "LEFT JOIN transcriptionists t ON mr.transcriptionist_id = t.transcriptionist_id ";

    public int addReport(MedicalReport report) throws DatabaseOperationException {
        String sql = "INSERT INTO medical_reports "
                + "(request_id, audio_id, doctor_id, transcriptionist_id, patient_name, patient_age, "
                + "patient_gender, diagnosis_summary, transcription_content, report_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (report.getRequestId() != null) {
                ps.setInt(1, report.getRequestId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setInt(2, report.getAudioId());
            ps.setInt(3, report.getDoctorId());
            if (report.getTranscriptionistId() != null) {
                ps.setInt(4, report.getTranscriptionistId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, report.getPatientName());
            ps.setInt(6, report.getPatientAge());
            ps.setString(7, report.getPatientGender());
            ps.setString(8, report.getDiagnosisSummary());
            ps.setString(9, report.getTranscriptionContent());
            ps.setDate(10, Date.valueOf(report.getReportDate()));

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    report.setReportId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to create medical report: " + e.getMessage(), e);
        }
    }

    public List<MedicalReport> getAllReports() throws DatabaseOperationException {
        String sql = BASE_SELECT + "ORDER BY mr.report_id ASC";
        List<MedicalReport> reports = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                reports.add(mapRow(rs));
            }
            return reports;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to retrieve medical reports: " + e.getMessage(), e);
        }
    }

    public MedicalReport getReportById(int reportId) throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE mr.report_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to search medical report: " + e.getMessage(), e);
        }
    }

    public boolean existsByRequestId(int requestId) throws DatabaseOperationException {
        String sql = "SELECT COUNT(*) FROM medical_reports WHERE request_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to verify existing report for request: " + e.getMessage(), e);
        }
    }

    public boolean updateReportContent(int reportId, String diagnosisSummary, String transcriptionContent)
            throws DatabaseOperationException {
        String sql = "UPDATE medical_reports SET diagnosis_summary = ?, transcription_content = ? WHERE report_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, diagnosisSummary);
            ps.setString(2, transcriptionContent);
            ps.setInt(3, reportId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update medical report: " + e.getMessage(), e);
        }
    }

    public boolean deleteReport(int reportId) throws DatabaseOperationException {
        String sql = "DELETE FROM medical_reports WHERE report_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, reportId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to delete medical report: " + e.getMessage(), e);
        }
    }

    private MedicalReport mapRow(ResultSet rs) throws SQLException {
        int reqIdRaw = rs.getInt("request_id");
        Integer reqId = rs.wasNull() ? null : reqIdRaw;

        int transIdRaw = rs.getInt("transcriptionist_id");
        Integer transId = rs.wasNull() ? null : transIdRaw;

        return new MedicalReport(
                rs.getInt("report_id"),
                reqId,
                rs.getInt("audio_id"),
                rs.getInt("doctor_id"),
                transId,
                rs.getString("doctor_name"),
                rs.getString("transcriptionist_name"),
                rs.getString("audio_file_name"),
                rs.getString("patient_name"),
                rs.getInt("patient_age"),
                rs.getString("patient_gender"),
                rs.getString("diagnosis_summary"),
                rs.getString("transcription_content"),
                rs.getDate("report_date").toLocalDate()
        );
    }
}
