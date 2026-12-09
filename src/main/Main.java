package main;

import database.DatabaseConnection;
import exception.DatabaseOperationException;
import exception.DuplicateRecordException;
import exception.EmptyQueueException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.AudioFile;
import model.DashboardStats;
import model.Doctor;
import model.MedicalReport;
import model.TranscriptionRequest;
import model.Transcriptionist;
import model.User;
import service.AudioFileService;
import service.DashboardService;
import service.DoctorService;
import service.MedicalReportService;
import service.TranscriptionQueueService;
import service.TranscriptionistService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Console entry point for the Medical Transcription Service System.
 * Student: PRAVEEN P | Register Number: 2117250020308
 */
public class Main {

    private static final Scanner scanner = new Scanner(System.in);

    private static final DoctorService doctorService = new DoctorService();
    private static final AudioFileService audioFileService = new AudioFileService();
    private static final TranscriptionistService transcriptionistService = new TranscriptionistService();
    private static final TranscriptionQueueService queueService = new TranscriptionQueueService();
    private static final MedicalReportService reportService = new MedicalReportService();
    private static final DashboardService dashboardService = new DashboardService();

    public static void main(String[] args) {
        if (!initializeDatabaseAndQueue()) {
            System.out.println("Exiting application. Please verify MySQL setup and config.properties.");
            return;
        }

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Enter your choice: ");
            System.out.println();

            switch (choice) {
                case 1 -> handleDoctorMenu();
                case 2 -> handleAudioFileMenu();
                case 3 -> handleTranscriptionistMenu();
                case 4 -> handleQueueMenu();
                case 5 -> handleReportMenu();
                case 6 -> displayDashboard();
                case 7 -> {
                    System.out.println("Thank you for using the Medical Transcription Service System. Goodbye!");
                    running = false;
                }
                default -> System.out.println("[Error] Invalid choice. Please enter a number between 1 and 7.");
            }
        }
        scanner.close();
    }

    private static boolean initializeDatabaseAndQueue() {
        System.out.println("Connecting to MySQL database (medical_transcription_db)...");
        if (!DatabaseConnection.testConnection()) {
            System.out.println("[Warning] Could not connect using current config.properties / environment settings.");
            System.out.print("Do you want to enter MySQL credentials now? (y/n): ");
            String answer = scanner.nextLine().trim();
            if (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) {
                System.out.print("Enter MySQL username [root]: ");
                String user = scanner.nextLine().trim();
                if (user.isEmpty()) {
                    user = "root";
                }
                System.out.print("Enter MySQL password: ");
                String pass = scanner.nextLine();
                DatabaseConnection.configure(DatabaseConnection.getUrl(), user, pass);
            }
        }

        try {
            queueService.syncQueueFromDatabase();
            System.out.println("[Success] Connected to MySQL. Loaded "
                    + queueService.getQueueSize() + " pending request(s) into the FIFO Queue.");
            return true;
        } catch (DatabaseOperationException e) {
            System.out.println("[Error] Database initialization failed: " + e.getMessage());
            return false;
        }
    }

    private static void printMainMenu() {
        System.out.println("\n========================================");
        System.out.println(" MEDICAL TRANSCRIPTION SERVICE SYSTEM");
        System.out.println("========================================\n");
        System.out.println("1. Doctor Management");
        System.out.println("2. Audio File Management");
        System.out.println("3. Transcriptionist Management");
        System.out.println("4. Manage Transcription Queue");
        System.out.println("5. Medical Report Management");
        System.out.println("6. View Dashboard");
        System.out.println("7. Exit\n");
    }

    // -------------------------------------------------------------------------
    // Module 1: Doctor Management
    // -------------------------------------------------------------------------
    private static void handleDoctorMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Doctor Management ---");
            System.out.println("1. Add New Doctor");
            System.out.println("2. View All Doctors");
            System.out.println("3. Search Doctor by ID");
            System.out.println("4. Update Doctor Details");
            System.out.println("5. Delete Doctor Record");
            System.out.println("6. Back to Main Menu");

            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> addDoctor();
                    case 2 -> viewAllDoctors();
                    case 3 -> searchDoctorById();
                    case 4 -> updateDoctor();
                    case 5 -> deleteDoctor();
                    case 6 -> back = true;
                    default -> System.out.println("[Error] Invalid option. Choose 1-6.");
                }
            } catch (ValidationException | DuplicateRecordException | ResourceNotFoundException
                     | DatabaseOperationException e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static void addDoctor()
            throws ValidationException, DuplicateRecordException, DatabaseOperationException {
        String name = readNonEmptyString("Enter Doctor Name: ");
        String email = readNonEmptyString("Enter Email: ");
        String phone = readNonEmptyString("Enter Phone Number: ");
        String specialization = readNonEmptyString("Enter Specialization: ");
        String license = readNonEmptyString("Enter Medical License Number: ");
        String department = readNonEmptyString("Enter Department: ");

        Doctor doctor = doctorService.addDoctor(name, email, phone, specialization, license, department);
        System.out.println("[Success] Doctor added successfully!");
        printUserProfile(doctor);
    }

    private static void viewAllDoctors() throws DatabaseOperationException {
        List<Doctor> doctors = doctorService.getAllDoctors();
        if (doctors.isEmpty()) {
            System.out.println("No doctors registered in the database.");
            return;
        }
        System.out.println("\n--- Registered Doctors ---");
        for (Doctor d : doctors) {
            printUserProfile(d);
        }
    }

    private static void searchDoctorById() throws ResourceNotFoundException, DatabaseOperationException {
        int id = readInt("Enter Doctor ID: ");
        Doctor doctor = doctorService.getDoctorById(id);
        System.out.println("\n--- Doctor Found ---");
        printUserProfile(doctor);
    }

    private static void updateDoctor()
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        int id = readInt("Enter Doctor ID to update: ");
        Doctor existing = doctorService.getDoctorById(id);
        System.out.println("Current Record: " + existing.displayDetails());
        System.out.println("Press Enter to keep the current value.");

        String name = readStringWithDefault("Name", existing.getName());
        String email = readStringWithDefault("Email", existing.getEmail());
        String phone = readStringWithDefault("Phone", existing.getPhone());
        String specialization = readStringWithDefault("Specialization", existing.getSpecialization());
        String license = readStringWithDefault("License Number", existing.getLicenseNumber());
        String department = readStringWithDefault("Department", existing.getDepartment());

        doctorService.updateDoctor(id, name, email, phone, specialization, license, department);
        System.out.println("[Success] Doctor ID " + id + " updated successfully.");
    }

    private static void deleteDoctor() throws ResourceNotFoundException, DatabaseOperationException {
        int id = readInt("Enter Doctor ID to delete: ");
        Doctor existing = doctorService.getDoctorById(id);
        System.out.print("Confirm deletion of " + existing.getName() + " (y/n): ");
        String confirm = scanner.nextLine().trim();
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("Deletion cancelled.");
            return;
        }
        doctorService.deleteDoctor(id);
        queueService.syncQueueFromDatabase();
        System.out.println("[Success] Doctor ID " + id + " deleted successfully.");
    }

    // -------------------------------------------------------------------------
    // Module 2: Audio File Management
    // -------------------------------------------------------------------------
    private static void handleAudioFileMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Audio File Management ---");
            System.out.println("1. Register Audio File");
            System.out.println("2. View All Audio Files");
            System.out.println("3. Search Audio File by ID");
            System.out.println("4. Search Audio Files by Keyword");
            System.out.println("5. Update Audio File Status");
            System.out.println("6. Back to Main Menu");

            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> registerAudioFile();
                    case 2 -> viewAllAudioFiles();
                    case 3 -> searchAudioById();
                    case 4 -> searchAudioByKeyword();
                    case 5 -> updateAudioStatus();
                    case 6 -> back = true;
                    default -> System.out.println("[Error] Invalid option. Choose 1-6.");
                }
            } catch (ValidationException | DuplicateRecordException | ResourceNotFoundException
                     | DatabaseOperationException e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static void registerAudioFile()
            throws ValidationException, DuplicateRecordException, ResourceNotFoundException, DatabaseOperationException {
        int doctorId = readInt("Enter Doctor ID: ");
        String fileName = readNonEmptyString("Enter Audio Filename (e.g., consult_101.wav): ");
        String filePath = readNonEmptyString("Enter Audio File Path (e.g., C:/dictations/consult_101.wav): ");
        int duration = readInt("Enter Duration in Seconds: ");
        LocalDate date = readDateWithDefault("Enter Recorded Date (YYYY-MM-DD, Enter for today): ", LocalDate.now());
        System.out.print("Enter Notes (optional): ");
        String notes = scanner.nextLine();

        AudioFile audio = audioFileService.registerAudioFile(doctorId, fileName, filePath, duration, date, notes);
        System.out.println("[Success] Audio file registered: " + audio);
    }

    private static void viewAllAudioFiles() throws DatabaseOperationException {
        List<AudioFile> files = audioFileService.getAllAudioFiles();
        if (files.isEmpty()) {
            System.out.println("No audio files found.");
            return;
        }
        System.out.println("\n--- Submitted Audio Files ---");
        for (AudioFile af : files) {
            System.out.println(af);
        }
    }

    private static void searchAudioById() throws ResourceNotFoundException, DatabaseOperationException {
        int audioId = readInt("Enter Audio ID: ");
        AudioFile audio = audioFileService.searchAudioFiles(audioId);
        System.out.println("\n--- Audio File Found ---");
        System.out.println(audio);
    }

    private static void searchAudioByKeyword() throws ValidationException, DatabaseOperationException {
        String keyword = readNonEmptyString("Enter search keyword (filename, doctor name, or status): ");
        List<AudioFile> results = audioFileService.searchAudioFiles(keyword);
        if (results.isEmpty()) {
            System.out.println("No matching audio files found for '" + keyword + "'.");
            return;
        }
        System.out.println("\n--- Matching Audio Files ---");
        for (AudioFile af : results) {
            System.out.println(af);
        }
    }

    private static void updateAudioStatus()
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        int audioId = readInt("Enter Audio ID: ");
        String status = readNonEmptyString(
                "Enter New Status (SUBMITTED / QUEUED / IN_PROGRESS / COMPLETED / CANCELLED): ");
        audioFileService.updateAudioFileStatus(audioId, status);
        System.out.println("[Success] Audio ID " + audioId + " status updated to " + status.toUpperCase() + ".");
    }

    // -------------------------------------------------------------------------
    // Module 3: Transcriptionist Management
    // -------------------------------------------------------------------------
    private static void handleTranscriptionistMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Transcriptionist Management ---");
            System.out.println("1. Add Transcriptionist");
            System.out.println("2. View All Transcriptionists");
            System.out.println("3. Assign Transcription Request");
            System.out.println("4. Track / Update Transcriptionist Availability");
            System.out.println("5. Update Transcriptionist Details");
            System.out.println("6. Back to Main Menu");

            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> addTranscriptionist();
                    case 2 -> viewAllTranscriptionists();
                    case 3 -> assignRequestToTranscriptionist();
                    case 4 -> trackAndUpdateAvailability();
                    case 5 -> updateTranscriptionist();
                    case 6 -> back = true;
                    default -> System.out.println("[Error] Invalid option. Choose 1-6.");
                }
            } catch (ValidationException | DuplicateRecordException | ResourceNotFoundException
                     | DatabaseOperationException e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static void addTranscriptionist()
            throws ValidationException, DuplicateRecordException, DatabaseOperationException {
        String name = readNonEmptyString("Enter Transcriptionist Name: ");
        String email = readNonEmptyString("Enter Email: ");
        String phone = readNonEmptyString("Enter Phone Number: ");
        String empCode = readNonEmptyString("Enter Employee Code (e.g., TR-101): ");
        String specialty = readNonEmptyString("Enter Specialty Area: ");
        String status = readStringWithDefault("Availability (AVAILABLE/BUSY/ON_LEAVE)", "AVAILABLE");

        Transcriptionist t = transcriptionistService.addTranscriptionist(
                name, email, phone, empCode, specialty, status);
        System.out.println("[Success] Transcriptionist added successfully!");
        printUserProfile(t);
    }

    private static void viewAllTranscriptionists() throws DatabaseOperationException {
        List<Transcriptionist> list = transcriptionistService.getAllTranscriptionists();
        if (list.isEmpty()) {
            System.out.println("No transcriptionists registered.");
            return;
        }
        System.out.println("\n--- Registered Transcriptionists ---");
        for (Transcriptionist t : list) {
            printUserProfile(t);
        }
    }

    private static void assignRequestToTranscriptionist()
            throws ResourceNotFoundException, ValidationException, DatabaseOperationException {
        List<TranscriptionRequest> pending = queueService.getPendingQueueSnapshot();
        if (pending.isEmpty()) {
            System.out.println("No PENDING transcription requests available to assign.");
            return;
        }
        System.out.println("\n--- Pending Requests ---");
        for (TranscriptionRequest r : pending) {
            System.out.println(r);
        }

        List<Transcriptionist> available = transcriptionistService.getAvailableTranscriptionists();
        if (available.isEmpty()) {
            System.out.println("No AVAILABLE transcriptionists right now. Update availability first.");
            return;
        }
        System.out.println("\n--- Available Transcriptionists ---");
        for (Transcriptionist t : available) {
            printUserProfile(t);
        }

        int requestId = readInt("Enter Request ID to assign: ");
        int transId = readInt("Enter Transcriptionist ID: ");
        TranscriptionRequest assigned = queueService.assignRequestToTranscriptionist(requestId, transId);
        System.out.println("[Success] Request assigned: " + assigned);
    }

    private static void trackAndUpdateAvailability()
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        viewAllTranscriptionists();
        System.out.print("Do you want to update any transcriptionist's availability? (y/n): ");
        String ans = scanner.nextLine().trim();
        if (!ans.equalsIgnoreCase("y")) {
            return;
        }
        int id = readInt("Enter Transcriptionist ID: ");
        String status = readNonEmptyString("Enter New Availability (AVAILABLE / BUSY / ON_LEAVE): ");
        transcriptionistService.updateAvailability(id, status);
        System.out.println("[Success] Availability updated to " + status.toUpperCase() + ".");
    }

    private static void updateTranscriptionist()
            throws ValidationException, ResourceNotFoundException, DuplicateRecordException, DatabaseOperationException {
        int id = readInt("Enter Transcriptionist ID to update: ");
        Transcriptionist existing = transcriptionistService.getTranscriptionistById(id);
        System.out.println("Current Record: " + existing.displayDetails());
        System.out.println("Press Enter to keep the current value.");

        String name = readStringWithDefault("Name", existing.getName());
        String email = readStringWithDefault("Email", existing.getEmail());
        String phone = readStringWithDefault("Phone", existing.getPhone());
        String empCode = readStringWithDefault("Employee Code", existing.getEmployeeCode());
        String specialty = readStringWithDefault("Specialty Area", existing.getSpecialtyArea());
        String status = readStringWithDefault("Availability Status", existing.getAvailabilityStatus());

        transcriptionistService.updateTranscriptionist(id, name, email, phone, empCode, specialty, status);
        System.out.println("[Success] Transcriptionist ID " + id + " updated successfully.");
    }

    // -------------------------------------------------------------------------
    // Module 4: Manage Transcription Queue (FIFO)
    // -------------------------------------------------------------------------
    private static void handleQueueMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Manage Transcription Queue (FIFO) ---");
            System.out.println("1. Enqueue Transcription Request");
            System.out.println("2. Dequeue & Process Oldest Request (FIFO)");
            System.out.println("3. Peek Next Pending Request");
            System.out.println("4. Display All Pending Requests in Queue");
            System.out.println("5. Check if Queue is Empty");
            System.out.println("6. View All Requests History (MySQL)");
            System.out.println("7. Back to Main Menu");

            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> enqueueRequest();
                    case 2 -> dequeueAndProcessRequest();
                    case 3 -> peekQueue();
                    case 4 -> queueService.displayQueue();
                    case 5 -> checkQueueEmpty();
                    case 6 -> viewAllRequestsHistory();
                    case 7 -> back = true;
                    default -> System.out.println("[Error] Invalid option. Choose 1-7.");
                }
            } catch (EmptyQueueException | ValidationException | DuplicateRecordException
                     | ResourceNotFoundException | DatabaseOperationException e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static void enqueueRequest()
            throws ValidationException, DuplicateRecordException, ResourceNotFoundException, DatabaseOperationException {
        viewAllAudioFiles();
        int audioId = readInt("Enter Audio File ID to enqueue: ");
        String priority = readStringWithDefault("Priority (NORMAL/HIGH/URGENT)", "NORMAL");
        System.out.print("Enter Request Notes (optional): ");
        String notes = scanner.nextLine();

        TranscriptionRequest request = queueService.enqueueRequest(audioId, priority, notes);
        System.out.println("[Success] Enqueued request in FIFO order: " + request);
    }

    private static void dequeueAndProcessRequest()
            throws EmptyQueueException, ValidationException, DuplicateRecordException,
                   ResourceNotFoundException, DatabaseOperationException {
        TranscriptionRequest next = queueService.peekNextRequest();
        System.out.println("Next (Oldest) Request in Queue: " + next);

        List<Transcriptionist> available = transcriptionistService.getAvailableTranscriptionists();
        if (available.isEmpty()) {
            System.out.println("[Warning] No AVAILABLE transcriptionists found. Please mark one AVAILABLE first.");
            return;
        }
        System.out.println("\n--- Available Transcriptionists ---");
        for (Transcriptionist t : available) {
            printUserProfile(t);
        }

        int transId = readInt("Enter Transcriptionist ID to process this request: ");
        System.out.print("Create Medical Report immediately upon dequeue? (y/n): ");
        String createNow = scanner.nextLine().trim();

        boolean completeDirectly = createNow.equalsIgnoreCase("y") || createNow.equalsIgnoreCase("yes");
        TranscriptionRequest processed = queueService.dequeueAndProcessNext(transId, completeDirectly);
        System.out.println("[Success] Dequeued Request ID " + processed.getRequestId()
                + " -> Assigned to " + processed.getTranscriptionistName()
                + " | Status: " + processed.getStatus());

        if (completeDirectly) {
            System.out.println("\nEnter Medical Report details for Request ID " + processed.getRequestId() + ":");
            createReportPromptForRequest(processed.getRequestId());
        }
    }

    private static void peekQueue() throws EmptyQueueException {
        TranscriptionRequest next = queueService.peekNextRequest();
        System.out.println("--- Peek: Oldest Pending Request ---");
        System.out.println(next);
    }

    private static void checkQueueEmpty() {
        if (queueService.isQueueEmpty()) {
            System.out.println("Queue Status: EMPTY (0 pending requests).");
        } else {
            System.out.println("Queue Status: NOT EMPTY (" + queueService.getQueueSize() + " pending request(s)).");
        }
    }

    private static void viewAllRequestsHistory() throws DatabaseOperationException {
        List<TranscriptionRequest> all = queueService.getAllRequests();
        if (all.isEmpty()) {
            System.out.println("No transcription requests recorded yet.");
            return;
        }
        System.out.println("\n--- All Transcription Requests (MySQL) ---");
        for (TranscriptionRequest r : all) {
            System.out.println(r);
        }
    }

    // -------------------------------------------------------------------------
    // Module 5: Medical Report Management
    // -------------------------------------------------------------------------
    private static void handleReportMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- Medical Report Management ---");
            System.out.println("1. Create Medical Transcription Report");
            System.out.println("2. View All Completed Reports");
            System.out.println("3. Search Report by Report ID");
            System.out.println("4. Update Report Content");
            System.out.println("5. Delete Report");
            System.out.println("6. Back to Main Menu");

            int choice = readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> createMedicalReport();
                    case 2 -> viewAllReports();
                    case 3 -> searchReportById();
                    case 4 -> updateReportContent();
                    case 5 -> deleteReport();
                    case 6 -> back = true;
                    default -> System.out.println("[Error] Invalid option. Choose 1-6.");
                }
            } catch (ValidationException | DuplicateRecordException | ResourceNotFoundException
                     | DatabaseOperationException e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static void createMedicalReport()
            throws ValidationException, DuplicateRecordException, ResourceNotFoundException, DatabaseOperationException {
        System.out.println("Create report from:");
        System.out.println("1. Transcription Request ID (recommended)");
        System.out.println("2. Audio File ID directly");
        int mode = readInt("Select option (1 or 2): ");

        if (mode == 1) {
            List<TranscriptionRequest> inProgress = queueService.getInProgressRequests();
            if (!inProgress.isEmpty()) {
                System.out.println("\n--- In-Progress Requests ---");
                for (TranscriptionRequest r : inProgress) {
                    System.out.println(r);
                }
            }
            int requestId = readInt("Enter Transcription Request ID: ");
            createReportPromptForRequest(requestId);
            queueService.syncQueueFromDatabase();
        } else if (mode == 2) {
            int audioId = readInt("Enter Audio File ID: ");
            Integer transId = readOptionalInt("Enter Transcriptionist ID (or Enter to skip): ");

            String patientName = readNonEmptyString("Enter Patient Name: ");
            int patientAge = readInt("Enter Patient Age: ");
            String patientGender = readNonEmptyString("Enter Patient Gender: ");
            String diagnosis = readNonEmptyString("Enter Diagnosis Summary: ");
            String content = readNonEmptyString("Enter Transcription Content: ");
            LocalDate reportDate = readDateWithDefault("Enter Report Date (YYYY-MM-DD, Enter for today): ", LocalDate.now());

            MedicalReport report = reportService.createReportForAudio(
                    audioId, transId, patientName, patientAge, patientGender, diagnosis, content, reportDate);
            System.out.println("[Success] Medical Report created successfully!");
            System.out.println(report.displayFullReport());
        } else {
            System.out.println("[Error] Invalid option.");
        }
    }

    private static void createReportPromptForRequest(int requestId)
            throws ValidationException, DuplicateRecordException, ResourceNotFoundException, DatabaseOperationException {
        String patientName = readNonEmptyString("Enter Patient Name: ");
        int patientAge = readInt("Enter Patient Age: ");
        String patientGender = readNonEmptyString("Enter Patient Gender: ");
        String diagnosis = readNonEmptyString("Enter Diagnosis Summary: ");
        String content = readNonEmptyString("Enter Transcription Content: ");
        LocalDate reportDate = readDateWithDefault("Enter Report Date (YYYY-MM-DD, Enter for today): ", LocalDate.now());

        MedicalReport report = reportService.createReportForRequest(
                requestId, patientName, patientAge, patientGender, diagnosis, content, reportDate);
        System.out.println("[Success] Medical Report created successfully!");
        System.out.println(report.displayFullReport());
    }

    private static void viewAllReports() throws DatabaseOperationException {
        List<MedicalReport> reports = reportService.getAllReports();
        if (reports.isEmpty()) {
            System.out.println("No medical reports found.");
            return;
        }
        System.out.println("\n--- Completed Medical Reports ---");
        for (MedicalReport report : reports) {
            System.out.println(report.displayFullReport());
        }
    }

    private static void searchReportById() throws ResourceNotFoundException, DatabaseOperationException {
        int reportId = readInt("Enter Report ID: ");
        MedicalReport report = reportService.getReportById(reportId);
        System.out.println(report.displayFullReport());
    }

    private static void updateReportContent()
            throws ValidationException, ResourceNotFoundException, DatabaseOperationException {
        int reportId = readInt("Enter Report ID to update: ");
        MedicalReport existing = reportService.getReportById(reportId);
        System.out.println("Current Diagnosis: " + existing.getDiagnosisSummary());
        System.out.println("Current Content  : " + existing.getTranscriptionContent());

        String diagnosis = readStringWithDefault("New Diagnosis Summary", existing.getDiagnosisSummary());
        String content = readStringWithDefault("New Transcription Content", existing.getTranscriptionContent());
        reportService.updateReportContent(reportId, diagnosis, content);
        System.out.println("[Success] Medical Report ID " + reportId + " updated successfully.");
    }

    private static void deleteReport() throws ResourceNotFoundException, DatabaseOperationException {
        int reportId = readInt("Enter Report ID to delete: ");
        MedicalReport existing = reportService.getReportById(reportId);
        System.out.print("Confirm deletion of Report #" + existing.getReportId()
                + " for patient " + existing.getPatientName() + " (y/n): ");
        String confirm = scanner.nextLine().trim();
        if (!confirm.equalsIgnoreCase("y")) {
            System.out.println("Deletion cancelled.");
            return;
        }
        reportService.deleteReport(reportId);
        System.out.println("[Success] Medical Report ID " + reportId + " deleted successfully.");
    }

    // -------------------------------------------------------------------------
    // Dashboard
    // -------------------------------------------------------------------------
    private static void displayDashboard() {
        try {
            DashboardStats stats = dashboardService.getDashboardStats();
            System.out.println("========================================");
            System.out.println("           SYSTEM DASHBOARD");
            System.out.println("========================================");
            System.out.println("Total Doctors                 : " + stats.getTotalDoctors());
            System.out.println("Total Transcriptionists       : " + stats.getTotalTranscriptionists());
            System.out.println("Total Audio Files             : " + stats.getTotalAudioFiles());
            System.out.println("Pending Transcription Requests: " + stats.getPendingRequests());
            System.out.println("In-Memory FIFO Queue Size     : " + queueService.getQueueSize());
            System.out.println("Completed Transcriptions      : " + stats.getCompletedTranscriptions());
            System.out.println("Total Medical Reports         : " + stats.getTotalMedicalReports());
            System.out.println("========================================");
        } catch (DatabaseOperationException e) {
            System.out.println("[Error] Unable to load dashboard: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Polymorphic Helper & Console Input Helpers
    // -------------------------------------------------------------------------
    private static void printUserProfile(User user) {
        // Demonstrates runtime polymorphism via abstract User reference
        System.out.println(user.displayDetails());
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("[Error] Please enter a valid integer.");
            }
        }
    }

    private static Integer readOptionalInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("[Error] Please enter a valid integer or press Enter to skip.");
            }
        }
    }

    private static String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("[Error] This field cannot be empty.");
        }
    }

    private static String readStringWithDefault(String label, String currentValue) {
        System.out.print(label + " [" + currentValue + "]: ");
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? currentValue : input;
    }

    private static LocalDate readDateWithDefault(String prompt, LocalDate defaultDate) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return defaultDate;
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("[Error] Invalid date format. Please use YYYY-MM-DD.");
            }
        }
    }
}
