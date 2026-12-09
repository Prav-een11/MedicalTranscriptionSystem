package ui;

import service.AudioFileService;
import service.DashboardService;
import service.DoctorService;
import service.MedicalReportService;
import service.TranscriptionQueueService;
import service.TranscriptionistService;

/**
 * Shared registry of service layer instances used across all Swing GUI panels,
 * ensuring the in-memory FIFO QueueManager stays synchronized everywhere.
 */
public class ServiceContext {

    private final DoctorService doctorService;
    private final AudioFileService audioFileService;
    private final TranscriptionistService transcriptionistService;
    private final TranscriptionQueueService queueService;
    private final MedicalReportService reportService;
    private final DashboardService dashboardService;

    public ServiceContext() {
        this.doctorService = new DoctorService();
        this.audioFileService = new AudioFileService();
        this.transcriptionistService = new TranscriptionistService();
        this.queueService = new TranscriptionQueueService();
        this.reportService = new MedicalReportService();
        this.dashboardService = new DashboardService();
    }

    public DoctorService getDoctorService() {
        return doctorService;
    }

    public AudioFileService getAudioFileService() {
        return audioFileService;
    }

    public TranscriptionistService getTranscriptionistService() {
        return transcriptionistService;
    }

    public TranscriptionQueueService getQueueService() {
        return queueService;
    }

    public MedicalReportService getReportService() {
        return reportService;
    }

    public DashboardService getDashboardService() {
        return dashboardService;
    }
}
