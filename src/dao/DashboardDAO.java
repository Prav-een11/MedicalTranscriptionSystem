package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.DashboardStats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data Access Object for aggregating real-time dashboard counts from MySQL.
 */
public class DashboardDAO {

    public DashboardStats fetchDashboardStats() throws DatabaseOperationException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int totalDoctors = queryCount(conn, "SELECT COUNT(*) FROM doctors");
            int totalTranscriptionists = queryCount(conn, "SELECT COUNT(*) FROM transcriptionists");
            int totalAudioFiles = queryCount(conn, "SELECT COUNT(*) FROM audio_files");
            int pendingRequests = queryCount(conn,
                    "SELECT COUNT(*) FROM transcription_requests WHERE status = 'PENDING'");
            int completedTranscriptions = queryCount(conn,
                    "SELECT COUNT(*) FROM transcription_requests WHERE status = 'COMPLETED'");
            int totalReports = queryCount(conn, "SELECT COUNT(*) FROM medical_reports");

            return new DashboardStats(
                    totalDoctors,
                    totalTranscriptionists,
                    totalAudioFiles,
                    pendingRequests,
                    completedTranscriptions,
                    totalReports
            );
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to fetch dashboard statistics: " + e.getMessage(), e);
        }
    }

    private int queryCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
