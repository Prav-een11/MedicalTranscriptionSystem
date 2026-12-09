package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.TranscriptionRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for transcription_requests table.
 * Keeps MySQL transcription request records synchronized with the in-memory FIFO Queue.
 */
public class TranscriptionRequestDAO {

    private static final String BASE_SELECT =
            "SELECT tr.request_id, tr.audio_id, tr.doctor_id, tr.transcriptionist_id, "
                    + "af.file_name AS audio_file_name, d.name AS doctor_name, t.name AS transcriptionist_name, "
                    + "tr.priority, tr.request_notes, tr.status, tr.requested_at, tr.completed_at "
                    + "FROM transcription_requests tr "
                    + "JOIN audio_files af ON tr.audio_id = af.audio_id "
                    + "JOIN doctors d ON tr.doctor_id = d.doctor_id "
                    + "LEFT JOIN transcriptionists t ON tr.transcriptionist_id = t.transcriptionist_id ";

    public int addRequest(TranscriptionRequest request) throws DatabaseOperationException {
        String sql = "INSERT INTO transcription_requests (audio_id, doctor_id, transcriptionist_id, priority, request_notes, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, request.getAudioId());
            ps.setInt(2, request.getDoctorId());
            if (request.getTranscriptionistId() != null) {
                ps.setInt(3, request.getTranscriptionistId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, request.getPriority());
            ps.setString(5, request.getRequestNotes());
            ps.setString(6, request.getStatus());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    request.setRequestId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to create transcription request: " + e.getMessage(), e);
        }
    }

    /**
     * Atomically inserts a PENDING transcription request and updates the audio file status to QUEUED
     * inside a single JDBC transaction to maintain foreign-key and status consistency.
     */
    public int createPendingRequestAndQueueAudio(TranscriptionRequest request) throws DatabaseOperationException {
        String insertSql = "INSERT INTO transcription_requests (audio_id, doctor_id, transcriptionist_id, priority, request_notes, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String updateAudioSql = "UPDATE audio_files SET status = 'QUEUED' WHERE audio_id = ?";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int generatedId = -1;
            try (PreparedStatement psInsert = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                psInsert.setInt(1, request.getAudioId());
                psInsert.setInt(2, request.getDoctorId());
                if (request.getTranscriptionistId() != null) {
                    psInsert.setInt(3, request.getTranscriptionistId());
                } else {
                    psInsert.setNull(3, Types.INTEGER);
                }
                psInsert.setString(4, request.getPriority());
                psInsert.setString(5, request.getRequestNotes());
                psInsert.setString(6, "PENDING");
                psInsert.executeUpdate();

                try (ResultSet rs = psInsert.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                        request.setRequestId(generatedId);
                    }
                }
            }

            if (generatedId <= 0) {
                throw new SQLException("Failed to obtain generated request_id for new transcription request.");
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(updateAudioSql)) {
                psUpdate.setInt(1, request.getAudioId());
                int updatedRows = psUpdate.executeUpdate();
                if (updatedRows == 0) {
                    throw new SQLException("Audio file ID " + request.getAudioId() + " not found during status update.");
                }
            }

            conn.commit();
            System.out.println("[DAO] Committed transcription_requests INSERT (request_id=" + generatedId
                    + ", audio_id=" + request.getAudioId() + ", doctor_id=" + request.getDoctorId()
                    + ", status=PENDING) and updated audio_files.status=QUEUED.");
            return generatedId;
        } catch (SQLException e) {
            System.err.println("[DAO SQL ERROR] SQLState=" + e.getSQLState()
                    + " ErrorCode=" + e.getErrorCode() + " Message=" + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                    System.err.println("[DAO] Transaction rolled back.");
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw new DatabaseOperationException(
                    "SQL Error (Code " + e.getErrorCode() + ", State " + e.getSQLState() + "): " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public List<TranscriptionRequest> getPendingRequestsFIFO() throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE tr.status = 'PENDING' ORDER BY tr.requested_at ASC, tr.request_id ASC";
        List<TranscriptionRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to load pending requests: " + e.getMessage(), e);
        }
    }

    public List<TranscriptionRequest> getRequestsByStatus(String status) throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE tr.status = ? ORDER BY tr.request_id ASC";
        List<TranscriptionRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to load requests by status: " + e.getMessage(), e);
        }
    }

    public List<TranscriptionRequest> getAllRequests() throws DatabaseOperationException {
        String sql = BASE_SELECT + "ORDER BY tr.request_id ASC";
        List<TranscriptionRequest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to load transcription requests: " + e.getMessage(), e);
        }
    }

    public TranscriptionRequest getRequestById(int requestId) throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE tr.request_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to find transcription request: " + e.getMessage(), e);
        }
    }

    public boolean hasActiveRequestForAudio(int audioId) throws DatabaseOperationException {
        String sql = "SELECT COUNT(*) FROM transcription_requests "
                + "WHERE audio_id = ? AND status IN ('PENDING', 'IN_PROGRESS')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, audioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to check active requests for audio: " + e.getMessage(), e);
        }
    }

    public boolean updateRequestProgress(int requestId, Integer transcriptionistId, String status)
            throws DatabaseOperationException {
        String sql = "COMPLETED".equalsIgnoreCase(status)
                ? "UPDATE transcription_requests SET transcriptionist_id = ?, status = ?, completed_at = CURRENT_TIMESTAMP WHERE request_id = ?"
                : "UPDATE transcription_requests SET transcriptionist_id = ?, status = ? WHERE request_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (transcriptionistId != null) {
                ps.setInt(1, transcriptionistId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, status);
            ps.setInt(3, requestId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update transcription request: " + e.getMessage(), e);
        }
    }

    private TranscriptionRequest mapRow(ResultSet rs) throws SQLException {
        int transIdRaw = rs.getInt("transcriptionist_id");
        Integer transId = rs.wasNull() ? null : transIdRaw;

        return new TranscriptionRequest(
                rs.getInt("request_id"),
                rs.getInt("audio_id"),
                rs.getInt("doctor_id"),
                transId,
                rs.getString("audio_file_name"),
                rs.getString("doctor_name"),
                rs.getString("transcriptionist_name"),
                rs.getString("priority"),
                rs.getString("request_notes"),
                rs.getString("status"),
                rs.getTimestamp("requested_at"),
                rs.getTimestamp("completed_at")
        );
    }
}
