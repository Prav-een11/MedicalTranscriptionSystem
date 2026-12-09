package dao;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import model.AudioFile;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for audio file metadata persistence in MySQL.
 */
public class AudioFileDAO {

    private static final String BASE_SELECT =
            "SELECT af.audio_id, af.doctor_id, d.name AS doctor_name, af.file_name, af.file_path, "
                    + "af.duration_seconds, af.recorded_date, af.status, af.notes "
                    + "FROM audio_files af "
                    + "JOIN doctors d ON af.doctor_id = d.doctor_id ";

    public int addAudioFile(AudioFile audioFile) throws DatabaseOperationException {
        String sql = "INSERT INTO audio_files (doctor_id, file_name, file_path, duration_seconds, recorded_date, status, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, audioFile.getDoctorId());
            ps.setString(2, audioFile.getFileName());
            ps.setString(3, audioFile.getFilePath());
            ps.setInt(4, audioFile.getDurationSeconds());
            ps.setDate(5, Date.valueOf(audioFile.getRecordedDate()));
            ps.setString(6, audioFile.getStatus());
            ps.setString(7, audioFile.getNotes());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    audioFile.setAudioId(id);
                    return id;
                }
            }
            return -1;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to register audio file: " + e.getMessage(), e);
        }
    }

    public List<AudioFile> getAllAudioFiles() throws DatabaseOperationException {
        String sql = BASE_SELECT + "ORDER BY af.audio_id ASC";
        List<AudioFile> files = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                files.add(mapRow(rs));
            }
            return files;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to retrieve audio files: " + e.getMessage(), e);
        }
    }

    public AudioFile getAudioFileById(int audioId) throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE af.audio_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, audioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to find audio file: " + e.getMessage(), e);
        }
    }

    public List<AudioFile> searchAudioFiles(String keyword) throws DatabaseOperationException {
        String sql = BASE_SELECT
                + "WHERE LOWER(af.file_name) LIKE LOWER(?) "
                + "OR LOWER(d.name) LIKE LOWER(?) "
                + "OR LOWER(af.status) LIKE LOWER(?) "
                + "ORDER BY af.audio_id ASC";
        List<AudioFile> matches = new ArrayList<>();
        String pattern = "%" + keyword + "%";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    matches.add(mapRow(rs));
                }
            }
            return matches;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to search audio files: " + e.getMessage(), e);
        }
    }

    public List<AudioFile> getAudioFilesByDoctorId(int doctorId) throws DatabaseOperationException {
        String sql = BASE_SELECT + "WHERE af.doctor_id = ? ORDER BY af.audio_id ASC";
        List<AudioFile> matches = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    matches.add(mapRow(rs));
                }
            }
            return matches;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to fetch doctor's audio files: " + e.getMessage(), e);
        }
    }

    public boolean existsByFileNameAndDoctor(String fileName, int doctorId) throws DatabaseOperationException {
        String sql = "SELECT COUNT(*) FROM audio_files WHERE LOWER(file_name) = LOWER(?) AND doctor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, fileName);
            ps.setInt(2, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to check duplicate audio file: " + e.getMessage(), e);
        }
    }

    public boolean updateAudioFileStatus(int audioId, String status) throws DatabaseOperationException {
        String sql = "UPDATE audio_files SET status = ? WHERE audio_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, audioId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseOperationException("Failed to update audio file status: " + e.getMessage(), e);
        }
    }

    private AudioFile mapRow(ResultSet rs) throws SQLException {
        return new AudioFile(
                rs.getInt("audio_id"),
                rs.getInt("doctor_id"),
                rs.getString("doctor_name"),
                rs.getString("file_name"),
                rs.getString("file_path"),
                rs.getInt("duration_seconds"),
                rs.getDate("recorded_date").toLocalDate(),
                rs.getString("status"),
                rs.getString("notes")
        );
    }
}
