package database;

import dao.AudioFileDAO;
import dao.DoctorDAO;
import dao.MedicalReportDAO;
import dao.TranscriptionRequestDAO;
import dao.TranscriptionistDAO;
import exception.DatabaseOperationException;
import model.AudioFile;
import model.Doctor;
import model.MedicalReport;
import model.TranscriptionRequest;
import model.Transcriptionist;
import service.AudioFileService;
import service.DoctorService;
import service.MedicalReportService;
import service.TranscriptionQueueService;
import service.TranscriptionistService;

import java.time.LocalDate;
import java.util.List;

/**
 * Idempotent sample data seeder that populates medical_transcription_db using
 * the existing DAO and Service layers up to the target record counts without
 * deleting existing records or inserting duplicates.
 */
public class SampleDataSeeder {

    public static final int TARGET_DOCTORS = 10;
    public static final int TARGET_TRANSCRIPTIONISTS = 10;
    public static final int TARGET_AUDIO_FILES = 20;
    public static final int TARGET_REQUESTS = 15;
    public static final int TARGET_REPORTS = 10;

    private final DoctorService doctorService = new DoctorService();
    private final TranscriptionistService transcriptionistService = new TranscriptionistService();
    private final AudioFileService audioFileService = new AudioFileService();
    private final TranscriptionQueueService queueService = new TranscriptionQueueService();
    private final MedicalReportService reportService = new MedicalReportService();

    private final DoctorDAO doctorDAO = new DoctorDAO();
    private final TranscriptionistDAO transcriptionistDAO = new TranscriptionistDAO();
    private final AudioFileDAO audioFileDAO = new AudioFileDAO();
    private final TranscriptionRequestDAO requestDAO = new TranscriptionRequestDAO();
    private final MedicalReportDAO reportDAO = new MedicalReportDAO();

    public static void main(String[] args) {
        SampleDataSeeder seeder = new SampleDataSeeder();
        try {
            SeedSummary summary = seeder.seedToTargets();
            System.out.println("=== Sample Data Seeding Summary ===");
            System.out.println("Doctors               : inserted " + summary.doctorsInserted
                    + " | total = " + summary.doctorsTotal);
            System.out.println("Transcriptionists     : inserted " + summary.transcriptionistsInserted
                    + " | total = " + summary.transcriptionistsTotal);
            System.out.println("Audio Files           : inserted " + summary.audioFilesInserted
                    + " | total = " + summary.audioFilesTotal);
            System.out.println("Transcription Requests: inserted " + summary.requestsInserted
                    + " | total = " + summary.requestsTotal);
            System.out.println("Medical Reports       : inserted " + summary.reportsInserted
                    + " | total = " + summary.reportsTotal);
        } catch (Exception e) {
            System.err.println("[Error] Sample data seeding failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    public SeedSummary seedToTargets() throws Exception {
        if (!DatabaseConnection.testConnection()) {
            throw new DatabaseOperationException("Cannot connect to MySQL at " + DatabaseConnection.getUrl());
        }

        int docsInserted = seedDoctors();
        int transInserted = seedTranscriptionists();
        int audioInserted = seedAudioFiles();
        int reqsInserted = seedTranscriptionRequests();
        int reportsInserted = seedMedicalReports();

        return new SeedSummary(
                docsInserted, doctorService.getAllDoctors().size(),
                transInserted, transcriptionistService.getAllTranscriptionists().size(),
                audioInserted, audioFileService.getAllAudioFiles().size(),
                reqsInserted, queueService.getAllRequests().size(),
                reportsInserted, reportService.getAllReports().size()
        );
    }

    private int seedDoctors() throws Exception {
        String[][] sampleDoctors = {
                {"Dr. Arun Kumar", "arun.kumar@medtrans-hosp.org", "9876501001", "Cardiology", "MED-TN-2001", "Cardiology"},
                {"Dr. Meera Nair", "meera.nair@medtrans-hosp.org", "9876501002", "Neurology", "MED-TN-2002", "Neurosciences"},
                {"Dr. Karthik Raja", "karthik.raja@medtrans-hosp.org", "9876501003", "Orthopedics", "MED-TN-2003", "Orthopedic Surgery"},
                {"Dr. Priya Sundaram", "priya.sundaram@medtrans-hosp.org", "9876501004", "Pediatrics", "MED-TN-2004", "Pediatrics"},
                {"Dr. Vikram Menon", "vikram.menon@medtrans-hosp.org", "9876501005", "Internal Medicine", "MED-TN-2005", "General Medicine"},
                {"Dr. Kavitha Iyer", "kavitha.iyer@medtrans-hosp.org", "9876501006", "Pulmonology", "MED-TN-2006", "Respiratory Care"},
                {"Dr. Rajesh Sharma", "rajesh.sharma@medtrans-hosp.org", "9876501007", "Dermatology", "MED-TN-2007", "Dermatology"},
                {"Dr. Divya Krishnan", "divya.krishnan@medtrans-hosp.org", "9876501008", "ENT", "MED-TN-2008", "Otolaryngology"},
                {"Dr. Senthil Nathan", "senthil.nathan@medtrans-hosp.org", "9876501009", "General Surgery", "MED-TN-2009", "Surgery"},
                {"Dr. Ananya Rao", "ananya.rao@medtrans-hosp.org", "9876501010", "Oncology", "MED-TN-2010", "Medical Oncology"}
        };

        int existingCount = doctorDAO.getAllDoctors().size();
        int inserted = 0;
        for (String[] row : sampleDoctors) {
            if (existingCount + inserted >= TARGET_DOCTORS) {
                break;
            }
            if (!doctorDAO.existsByEmailOrLicense(row[1], row[4], null)) {
                doctorService.addDoctor(row[0], row[1], row[2], row[3], row[4], row[5]);
                inserted++;
            }
        }
        return inserted;
    }

    private int seedTranscriptionists() throws Exception {
        String[][] sampleStaff = {
                {"Anitha Devi", "anitha.devi@medtrans-staff.org", "9123402001", "TR-301", "Cardiology & Internal Medicine", "AVAILABLE"},
                {"Suresh Babu", "suresh.babu@medtrans-staff.org", "9123402002", "TR-302", "Neurology & Neurosciences", "AVAILABLE"},
                {"Lakshmi Narayanan", "lakshmi.n@medtrans-staff.org", "9123402003", "TR-303", "Orthopedics & Surgery", "AVAILABLE"},
                {"Deepak Verma", "deepak.verma@medtrans-staff.org", "9123402004", "TR-304", "Pediatrics & General Medicine", "AVAILABLE"},
                {"Nandhini Selvam", "nandhini.s@medtrans-staff.org", "9123402005", "TR-305", "Pulmonology & Critical Care", "AVAILABLE"},
                {"Harishankar R", "harishankar.r@medtrans-staff.org", "9123402006", "TR-306", "ENT & Dermatology", "AVAILABLE"},
                {"Gayathri Mohan", "gayathri.m@medtrans-staff.org", "9123402007", "TR-307", "Oncology & Radiology", "AVAILABLE"},
                {"Prakash Rajendran", "prakash.r@medtrans-staff.org", "9123402008", "TR-308", "Cardiology & Surgery", "AVAILABLE"},
                {"Swathi Balasubramanian", "swathi.b@medtrans-staff.org", "9123402009", "TR-309", "General Medicine", "AVAILABLE"},
                {"Manoj Kumar", "manoj.k@medtrans-staff.org", "9123402010", "TR-310", "Orthopedics & Trauma", "ON_LEAVE"}
        };

        int existingCount = transcriptionistDAO.getAllTranscriptionists().size();
        int inserted = 0;
        for (String[] row : sampleStaff) {
            if (existingCount + inserted >= TARGET_TRANSCRIPTIONISTS) {
                break;
            }
            if (!transcriptionistDAO.existsByEmailOrCode(row[1], row[3], null)) {
                transcriptionistService.addTranscriptionist(row[0], row[1], row[2], row[3], row[4], row[5]);
                inserted++;
            }
        }
        return inserted;
    }

    private int seedAudioFiles() throws Exception {
        List<Doctor> doctors = doctorService.getAllDoctors();
        if (doctors.isEmpty()) {
            throw new IllegalStateException("Doctors must exist before seeding audio files.");
        }

        Object[][] sampleAudios = {
                {0, "cardio_hypertension_01.wav", "C:/dictations/2026/cardio_hypertension_01.wav", 215, LocalDate.of(2026, 12, 1), "Hypertension follow-up dictation"},
                {1, "neuro_migraine_02.wav", "C:/dictations/2026/neuro_migraine_02.wav", 280, LocalDate.of(2026, 12, 1), "Chronic migraine evaluation"},
                {2, "ortho_knee_mri_03.mp3", "C:/dictations/2026/ortho_knee_mri_03.mp3", 195, LocalDate.of(2026, 12, 2), "Right knee meniscus review"},
                {3, "peds_asthma_04.wav", "C:/dictations/2026/peds_asthma_04.wav", 160, LocalDate.of(2026, 12, 2), "Pediatric wheezing consultation"},
                {4, "med_diabetes_05.wav", "C:/dictations/2026/med_diabetes_05.wav", 240, LocalDate.of(2026, 12, 3), "Type 2 diabetes quarterly check"},
                {5, "pulm_copd_06.mp3", "C:/dictations/2026/pulm_copd_06.mp3", 305, LocalDate.of(2026, 12, 3), "Spirometry & COPD review"},
                {6, "derm_eczema_07.wav", "C:/dictations/2026/derm_eczema_07.wav", 135, LocalDate.of(2026, 12, 4), "Atopic dermatitis skin consult"},
                {7, "ent_sinusitis_08.wav", "C:/dictations/2026/ent_sinusitis_08.wav", 175, LocalDate.of(2026, 12, 4), "Acute maxillary sinusitis note"},
                {8, "surg_appendectomy_09.wav", "C:/dictations/2026/surg_appendectomy_09.wav", 340, LocalDate.of(2026, 12, 5), "Post-op laparoscopic summary"},
                {9, "onco_chemo_review_10.mp3", "C:/dictations/2026/onco_chemo_review_10.mp3", 290, LocalDate.of(2026, 12, 5), "Cycle 3 oncology follow-up"},
                {0, "cardio_arrhythmia_11.wav", "C:/dictations/2026/cardio_arrhythmia_11.wav", 260, LocalDate.of(2026, 12, 6), "Holter monitor interpretation"},
                {1, "neuro_vertigo_12.wav", "C:/dictations/2026/neuro_vertigo_12.wav", 205, LocalDate.of(2026, 12, 6), "Vestibular assessment dictation"},
                {2, "ortho_shoulder_13.wav", "C:/dictations/2026/ortho_shoulder_13.wav", 190, LocalDate.of(2026, 12, 7), "Rotator cuff physiotherapy review"},
                {4, "med_thyroid_14.mp3", "C:/dictations/2026/med_thyroid_14.mp3", 150, LocalDate.of(2026, 12, 7), "Hypothyroidism lab follow-up"},
                {5, "pulm_pneumonia_15.wav", "C:/dictations/2026/pulm_pneumonia_15.wav", 275, LocalDate.of(2026, 12, 8), "Chest X-ray & antibiotic plan"},
                {3, "peds_immunization_16.wav", "C:/dictations/2026/peds_immunization_16.wav", 125, LocalDate.of(2026, 12, 8), "Routine pediatric wellness note"},
                {6, "derm_psoriasis_17.mp3", "C:/dictations/2026/derm_psoriasis_17.mp3", 165, LocalDate.of(2026, 12, 8), "Plaque psoriasis topical regimen"},
                {7, "ent_otitis_18.wav", "C:/dictations/2026/ent_otitis_18.wav", 145, LocalDate.of(2026, 12, 9), "Bilateral otitis media exam"},
                {8, "surg_hernia_19.wav", "C:/dictations/2026/surg_hernia_19.wav", 230, LocalDate.of(2026, 12, 9), "Pre-op inguinal hernia clearance"},
                {9, "onco_biopsy_20.wav", "C:/dictations/2026/onco_biopsy_20.wav", 315, LocalDate.of(2026, 12, 9), "Duplicate/cancelled intake recording"}
        };

        int existingCount = audioFileDAO.getAllAudioFiles().size();
        int inserted = 0;
        for (Object[] row : sampleAudios) {
            if (existingCount + inserted >= TARGET_AUDIO_FILES) {
                break;
            }
            Doctor doc = doctors.get((int) row[0] % doctors.size());
            String fileName = (String) row[1];
            if (!audioFileDAO.existsByFileNameAndDoctor(fileName, doc.getDoctorId())) {
                audioFileService.registerAudioFile(
                        doc.getDoctorId(),
                        fileName,
                        (String) row[2],
                        (int) row[3],
                        (LocalDate) row[4],
                        (String) row[5]
                );
                inserted++;
            }
        }

        // Ensure the final audio file (index 19) is marked CANCELLED if it has no request and is still SUBMITTED
        List<AudioFile> allAudios = audioFileDAO.getAllAudioFiles();
        if (allAudios.size() >= 20) {
            AudioFile lastAudio = allAudios.get(19);
            if ("SUBMITTED".equalsIgnoreCase(lastAudio.getStatus())
                    && !requestDAO.hasActiveRequestForAudio(lastAudio.getAudioId())) {
                audioFileService.updateAudioFileStatus(lastAudio.getAudioId(), "CANCELLED");
            }
        }
        return inserted;
    }

    private int seedTranscriptionRequests() throws Exception {
        queueService.syncQueueFromDatabase();
        List<AudioFile> audios = audioFileDAO.getAllAudioFiles();
        List<Transcriptionist> staff = transcriptionistService.getAvailableTranscriptionists();
        int existingCount = requestDAO.getAllRequests().size();

        String[] priorities = {
                "NORMAL", "HIGH", "NORMAL", "URGENT", "NORMAL",
                "HIGH", "NORMAL", "NORMAL", "URGENT", "HIGH",
                "HIGH", "NORMAL", "URGENT", "HIGH", "NORMAL"
        };
        String[] reqNotes = {
                "Standard cardiology outpatient dictation",
                "Priority neurology clinic follow-up",
                "Orthopedic imaging review note",
                "Urgent pediatric respiratory consult",
                "Routine endocrine review",
                "Pulmonary function test summary",
                "Dermatology clinic note",
                "ENT outpatient summary",
                "Urgent post-operative discharge dictation",
                "Oncology treatment summary",
                "Holter ECG review - in transcription",
                "Vertigo workup - in transcription",
                "Urgent orthopedic clearance pending FIFO",
                "Endocrinology follow-up pending FIFO",
                "Pulmonology X-ray review pending FIFO"
        };

        int inserted = 0;
        for (int i = 0; i < audios.size() && (existingCount + inserted) < TARGET_REQUESTS; i++) {
            AudioFile af = audios.get(i);
            if ("CANCELLED".equalsIgnoreCase(af.getStatus())
                    || "COMPLETED".equalsIgnoreCase(af.getStatus())
                    || requestDAO.hasActiveRequestForAudio(af.getAudioId())) {
                continue;
            }
            int idx = existingCount + inserted;
            String priority = priorities[idx % priorities.length];
            String note = reqNotes[idx % reqNotes.length];
            queueService.enqueueRequest(af.getAudioId(), priority, note);
            inserted++;
        }

        // Transition 2 queued requests into IN_PROGRESS (assigned to 2 available transcriptionists)
        // leaving 3 PENDING requests in the FIFO queue and 10 requests ready for report completion.
        queueService.syncQueueFromDatabase();
        List<TranscriptionRequest> allReqs = requestDAO.getAllRequests();
        int inProgressCount = 0;
        for (TranscriptionRequest r : allReqs) {
            if ("IN_PROGRESS".equalsIgnoreCase(r.getStatus())) {
                inProgressCount++;
            }
        }

        // First process up to 10 requests through FIFO dequeue for reports, then up to 2 IN_PROGRESS
        int completedOrInReports = reportDAO.getAllReports().size();
        int neededInProgress = Math.max(0, 2 - inProgressCount);

        // If we just created the 15 requests cleanly, dequeue 10 for reports first, then 2 IN_PROGRESS,
        // leaving the newest 3 as PENDING in the FIFO queue!
        int staffIndex = 0;
        for (int i = 0; i < (10 - completedOrInReports) && !queueService.isQueueEmpty() && !staff.isEmpty(); i++) {
            Transcriptionist tr = staff.get(staffIndex % staff.size());
            queueService.dequeueAndProcessNext(tr.getTranscriptionistId(), true);
            staffIndex++;
        }

        // Refresh available staff before assigning IN_PROGRESS requests
        staff = transcriptionistService.getAvailableTranscriptionists();
        for (int i = 0; i < neededInProgress && !queueService.isQueueEmpty() && i < staff.size(); i++) {
            Transcriptionist tr = staff.get(i);
            queueService.dequeueAndProcessNext(tr.getTranscriptionistId(), false);
        }

        // Ensure transcriptionists currently working on IN_PROGRESS requests are marked BUSY
        for (TranscriptionRequest r : requestDAO.getRequestsByStatus("IN_PROGRESS")) {
            if (r.getTranscriptionistId() != null) {
                transcriptionistService.updateAvailability(r.getTranscriptionistId(), "BUSY");
            }
        }

        queueService.syncQueueFromDatabase();
        return inserted;
    }

    private int seedMedicalReports() throws Exception {
        List<TranscriptionRequest> completedRequests = requestDAO.getRequestsByStatus("COMPLETED");
        int existingCount = reportDAO.getAllReports().size();

        String[][] sampleReports = {
                {"Ramesh Natarajan", "58", "Male", "Essential Hypertension (Stage 1)",
                        "Patient presents for routine blood pressure follow-up. Resting BP 138/86 mmHg, pulse 74 bpm. Heart sounds S1 and S2 normal with no murmurs. Continue Amlodipine 5 mg once daily and low-sodium diet."},
                {"Sandhya Venkat", "34", "Female", "Classic Migraine without Aura",
                        "Patient reports 3 episodes of throbbing unilateral headache over the past month with photophobia. Cranial nerves II-XII intact. Prescribed Sumatriptan 50 mg PRN and hydration log."},
                {"Gopalakrishnan M", "46", "Male", "Medial Meniscus Tear - Right Knee",
                        "MRI of right knee demonstrates mild horizontal tear of the posterior horn of the medial meniscus without ligamentous disruption. Advised conservative physiotherapy and knee brace support."},
                {"Aarav Karthik", "9", "Male", "Mild Persistent Childhood Asthma",
                        "Pediatric patient exhibits occasional nocturnal cough and mild expiratory wheeze on exertion. Lungs clear at rest today. Prescribed Budesonide inhaler and spacer technique review."},
                {"Vasanthi Subramanian", "52", "Female", "Type 2 Diabetes Mellitus - Controlled",
                        "HbA1c improved from 7.6% to 6.8%. Fasting blood glucose 112 mg/dL. Foot examination normal with intact monofilament sensation. Continue Metformin 500 mg BID and quarterly review."},
                {"Muruganandam S", "64", "Male", "Moderate COPD - Stable",
                        "Spirometry shows FEV1/FVC ratio of 0.62 with mild improvement post-bronchodilator. Oxygen saturation 96% on room air. Advised Tiotropium maintenance inhaler and smoking cessation reinforcement."},
                {"Keerthana Ramesh", "24", "Female", "Atopic Dermatitis Flare",
                        "Erythematous pruritic plaques noted over bilateral antecubital fossae without secondary infection. Prescribed short-course topical Hydrocortisone 1% and fragrance-free emollient daily."},
                {"Nikhil Chandrasekhar", "31", "Male", "Acute Maxillary Sinusitis",
                        "Five-day history of facial pressure, nasal congestion, and mild low-grade fever. Anterior rhinoscopy reveals mucosal edema. Advised saline nasal irrigation and Amoxicillin-Clavulanate for 7 days."},
                {"Padmavathi K", "41", "Female", "Post-Laparoscopic Appendectomy Recovery",
                        "Day 7 post laparoscopic appendectomy. Port sites clean, dry, and healing well without erythema. Tolerating normal diet and ambulating comfortably. Sutures removed; resume light activity."},
                {"Balachandran T", "61", "Male", "Stage II Colon Adenocarcinoma - Cycle 3 Review",
                        "Patient tolerated third cycle of adjuvant chemotherapy with minimal nausea and normal CBC counts (WBC 6,200, Hb 12.4 g/dL). Continue scheduled oncology monitoring and supportive antiemetics."}
        };

        int inserted = 0;
        for (int i = 0; i < completedRequests.size() && (existingCount + inserted) < TARGET_REPORTS; i++) {
            TranscriptionRequest req = completedRequests.get(i);
            if (reportDAO.existsByRequestId(req.getRequestId())) {
                continue;
            }
            String[] r = sampleReports[(existingCount + inserted) % sampleReports.length];
            reportService.createReportForRequest(
                    req.getRequestId(),
                    r[0],
                    Integer.parseInt(r[1]),
                    r[2],
                    r[3],
                    r[4],
                    LocalDate.of(2026, 12, 1).plusDays(inserted)
            );
            inserted++;
        }
        return inserted;
    }

    public record SeedSummary(
            int doctorsInserted, int doctorsTotal,
            int transcriptionistsInserted, int transcriptionistsTotal,
            int audioFilesInserted, int audioFilesTotal,
            int requestsInserted, int requestsTotal,
            int reportsInserted, int reportsTotal
    ) {
    }
}
