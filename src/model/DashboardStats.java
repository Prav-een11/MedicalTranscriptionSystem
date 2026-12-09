package model;

/**
 * Holds summary statistics retrieved from MySQL for the system dashboard.
 */
public class DashboardStats {

    private int totalDoctors;
    private int totalTranscriptionists;
    private int totalAudioFiles;
    private int pendingRequests;
    private int completedTranscriptions;
    private int totalMedicalReports;

    public DashboardStats() {
    }

    public DashboardStats(int totalDoctors, int totalTranscriptionists, int totalAudioFiles,
                          int pendingRequests, int completedTranscriptions, int totalMedicalReports) {
        this.totalDoctors = totalDoctors;
        this.totalTranscriptionists = totalTranscriptionists;
        this.totalAudioFiles = totalAudioFiles;
        this.pendingRequests = pendingRequests;
        this.completedTranscriptions = completedTranscriptions;
        this.totalMedicalReports = totalMedicalReports;
    }

    public int getTotalDoctors() {
        return totalDoctors;
    }

    public int getTotalTranscriptionists() {
        return totalTranscriptionists;
    }

    public int getTotalAudioFiles() {
        return totalAudioFiles;
    }

    public int getPendingRequests() {
        return pendingRequests;
    }

    public int getCompletedTranscriptions() {
        return completedTranscriptions;
    }

    public int getTotalMedicalReports() {
        return totalMedicalReports;
    }
}
