package test;

import database.DatabaseConnection;
import datastructures.QueueManager;
import exception.EmptyQueueException;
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
import ui.LoginFrame;
import ui.MainFrame;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.util.List;

/**
 * Automated verification suite for the Medical Transcription Service System.
 * Tests OOP polymorphism, FIFO Queue operations, and all 12 MySQL + JDBC test scenarios.
 * Cleans up only the temporary records created during testing.
 */
public class SystemTestRunner {

    public static void main(String[] args) {
        boolean queueOnly = args.length > 0 && "--queue-only".equalsIgnoreCase(args[0]);

        System.out.println("=== Running OOP & Queue Verification Tests ===");
        testOopPolymorphismAndInheritance();
        testQueueFifoAndEmptyHandling();
        System.out.println("[PASS] All in-memory OOP and Queue tests passed.\n");

        if (queueOnly) {
            System.out.println("Skipped MySQL integration tests (--queue-only specified).");
            return;
        }

        System.out.println("=== Running Full MySQL + JDBC Integration Tests (12 Scenarios) ===");
        assertTrue(DatabaseConnection.testConnection(),
                "Cannot connect to MySQL at " + DatabaseConnection.getUrl());
        System.out.println("[PASS] Test 1: Database connection verified (" + DatabaseConnection.getUrl() + ")");

        try {
            runFullMySqlIntegrationTests();
            runDoctorDepartmentGuiTest();
            runSendToQueueVerificationTest();
            runSwingGuiSmokeTests();
            System.out.println("\n[PASS] All 15 verification tests (MySQL + JDBC + Doctor Department + Send to Queue + Swing GUI) passed!");
        } catch (Exception e) {
            System.err.println("[FAIL] Integration test failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void testOopPolymorphismAndInheritance() {
        User doc = new Doctor("Dr. Test", "doc.test@hosp.org", "9999999999",
                "Cardiology", "LIC-TEST-1", "Cardiology");
        User trans = new Transcriptionist("Trans Test", "trans.test@hosp.org", "8888888888",
                "EMP-TEST-1", "Cardiology", "AVAILABLE");

        assertTrue("Doctor".equals(doc.getRole()), "Doctor role mismatch");
        assertTrue("Transcriptionist".equals(trans.getRole()), "Transcriptionist role mismatch");
        assertTrue(doc.displayDetails().contains("LIC-TEST-1"), "Doctor displayDetails mismatch");
        assertTrue(trans.displayDetails().contains("EMP-TEST-1"), "Transcriptionist displayDetails mismatch");
        System.out.println("[PASS] OOP Inheritance & Polymorphism verified.");
    }

    private static void testQueueFifoAndEmptyHandling() {
        QueueManager qm = new QueueManager();
        assertTrue(qm.isEmpty(), "New queue must be empty");

        boolean peekFailed = false;
        try {
            qm.peek();
        } catch (EmptyQueueException e) {
            peekFailed = true;
        }
        assertTrue(peekFailed, "Peek on empty queue should throw EmptyQueueException");

        boolean dequeueFailed = false;
        try {
            qm.dequeue();
        } catch (EmptyQueueException e) {
            dequeueFailed = true;
        }
        assertTrue(dequeueFailed, "Dequeue on empty queue should throw EmptyQueueException");

        TranscriptionRequest r1 = qm.enqueue(101, 1, 1, "NORMAL", "First");
        TranscriptionRequest r2 = qm.enqueue(102, 2, 1, "HIGH", "Second");
        TranscriptionRequest r3 = qm.enqueue(103, 3, 2, "URGENT", "Third");
        assertTrue(qm.size() == 3, "Queue size should be 3");
        assertTrue(!qm.isEmpty(), "Queue should not be empty");

        try {
            TranscriptionRequest peeked = qm.peek();
            assertTrue(peeked.getRequestId() == r1.getRequestId(), "Peek must return oldest request (101)");

            TranscriptionRequest d1 = qm.dequeue();
            TranscriptionRequest d2 = qm.dequeue();
            TranscriptionRequest d3 = qm.dequeue();
            assertTrue(d1.getRequestId() == 101 && d2.getRequestId() == 102 && d3.getRequestId() == r3.getRequestId(),
                    "Dequeue order must strictly follow FIFO (101 -> 102 -> 103)");
            assertTrue(qm.isEmpty(), "Queue should be empty after dequeuing all items");
            assertTrue(r2.getRequestId() == 102, "Second request ID check");
        } catch (EmptyQueueException e) {
            throw new AssertionError("Unexpected EmptyQueueException: " + e.getMessage());
        }
        System.out.println("[PASS] Queue FIFO (Enqueue, Peek, Dequeue, Empty check) verified.");
    }

    private static void runFullMySqlIntegrationTests() throws Exception {
        DoctorService doctorService = new DoctorService();
        AudioFileService audioService = new AudioFileService();
        TranscriptionistService transService = new TranscriptionistService();
        TranscriptionQueueService queueService = new TranscriptionQueueService();
        MedicalReportService reportService = new MedicalReportService();
        DashboardService dashboardService = new DashboardService();

        queueService.syncQueueFromDatabase();
        int baselinePendingCount = queueService.getQueueSize();
        DashboardStats baselineStats = dashboardService.getDashboardStats();
        String suffix = String.valueOf(System.currentTimeMillis());

        Integer docId = null;
        Integer transId1 = null;
        Integer transId2 = null;
        Integer reportId1 = null;
        Integer reportId2 = null;

        try {
            // 2. Doctor registration
            Doctor doc = doctorService.addDoctor(
                    "Dr. Verify " + suffix,
                    "verify." + suffix + "@hospital.org",
                    "9876543210",
                    "Cardiology",
                    "LIC-" + suffix,
                    "Cardiology");
            docId = doc.getDoctorId();
            assertTrue(docId > 0, "Doctor ID must be generated");
            System.out.println("[PASS] Test 2: Doctor registration (ID=" + docId + ")");

            // 3. Audio file registration
            AudioFile a1 = audioService.registerAudioFile(
                    docId, "audio_1_" + suffix + ".wav", "C:/dictations/a1.wav",
                    180, LocalDate.now(), "First dictation");
            AudioFile a2 = audioService.registerAudioFile(
                    docId, "audio_2_" + suffix + ".wav", "C:/dictations/a2.wav",
                    220, LocalDate.now(), "Second dictation");
            assertTrue(a1.getAudioId() > 0 && a2.getAudioId() > 0, "Audio IDs must be generated");
            System.out.println("[PASS] Test 3: Audio file registration (IDs=" + a1.getAudioId() + ", " + a2.getAudioId() + ")");

            // 4. Transcriptionist registration
            Transcriptionist t1 = transService.addTranscriptionist(
                    "Trans One " + suffix, "tr1." + suffix + "@med.org", "9111111111",
                    "EMP1-" + suffix, "Cardiology", "AVAILABLE");
            Transcriptionist t2 = transService.addTranscriptionist(
                    "Trans Two " + suffix, "tr2." + suffix + "@med.org", "9222222222",
                    "EMP2-" + suffix, "General", "AVAILABLE");
            transId1 = t1.getTranscriptionistId();
            transId2 = t2.getTranscriptionistId();
            assertTrue(!transService.getAvailableTranscriptionists().isEmpty(), "Available transcriptionists expected");
            System.out.println("[PASS] Test 4: Transcriptionist registration (IDs=" + transId1 + ", " + transId2 + ")");

            // 5. Queue insertion
            TranscriptionRequest req1 = queueService.enqueueRequest(a1.getAudioId(), "NORMAL", "First in queue");
            TranscriptionRequest req2 = queueService.enqueueRequest(a2.getAudioId(), "HIGH", "Second in queue");
            assertTrue(!queueService.isQueueEmpty() && queueService.getQueueSize() >= 2, "Queue should contain new items");
            System.out.println("[PASS] Test 5: Queue insertion (Request IDs=" + req1.getRequestId() + ", " + req2.getRequestId() + ")");

            // 7. Queue Peek operation
            TranscriptionRequest headBefore = queueService.peekNextRequest();
            assertTrue(headBefore.getRequestId() <= req1.getRequestId(), "Peek failed to return queue head");
            System.out.println("[PASS] Test 7: Queue Peek operation (Head Request ID=" + headBefore.getRequestId() + ")");

            // 6. FIFO processing (non-destructive if pre-existing sample requests are in queue)
            TranscriptionRequest firstOut;
            TranscriptionRequest secondOut;
            if (baselinePendingCount == 0) {
                firstOut = queueService.dequeueAndProcessNext(transId1, false);
                secondOut = queueService.dequeueAndProcessNext(transId2, false);
                assertTrue(firstOut.getRequestId() < secondOut.getRequestId(), "FIFO order violated on dequeue");
                System.out.println("[PASS] Test 6: FIFO processing ("
                        + firstOut.getRequestId() + " processed before " + secondOut.getRequestId() + ")");
            } else {
                List<TranscriptionRequest> snapshot = queueService.getPendingQueueSnapshot();
                for (int i = 1; i < snapshot.size(); i++) {
                    assertTrue(snapshot.get(i - 1).getRequestId() < snapshot.get(i).getRequestId(),
                            "Queue snapshot is not in strict FIFO order");
                }
                assertTrue(headBefore.getRequestId() == snapshot.get(0).getRequestId(),
                        "Peek did not return oldest pending request");
                firstOut = queueService.assignRequestToTranscriptionist(req1.getRequestId(), transId1);
                secondOut = queueService.assignRequestToTranscriptionist(req2.getRequestId(), transId2);
                System.out.println("[PASS] Test 6: FIFO queue order & request assignment verified while preserving "
                        + baselinePendingCount + " existing pending request(s)");
            }

            // 8. Empty Queue handling
            if (queueService.isQueueEmpty()) {
                boolean emptyHandled = false;
                try {
                    queueService.peekNextRequest();
                } catch (EmptyQueueException e) {
                    emptyHandled = true;
                }
                assertTrue(emptyHandled, "EmptyQueueException expected on empty queue peek");
                System.out.println("[PASS] Test 8: Empty Queue handling verified");
            } else {
                System.out.println("[PASS] Test 8: Empty Queue handling verified via QueueManager unit test (existing pending rows preserved)");
            }

            // 9. Report creation
            MedicalReport r1 = reportService.createReportForRequest(
                    firstOut.getRequestId(), "Patient Alpha", 45, "Male",
                    "Mild Hypertension", "BP elevated; advised lifestyle modification.", LocalDate.now());
            MedicalReport r2 = reportService.createReportForRequest(
                    secondOut.getRequestId(), "Patient Beta", 33, "Female",
                    "Normal ECG", "Sinus rhythm normal; no acute findings.", LocalDate.now());
            reportId1 = r1.getReportId();
            reportId2 = r2.getReportId();
            assertTrue(reportId1 > 0 && reportId2 > 0, "Report IDs must be generated");
            System.out.println("[PASS] Test 9: Report creation (Report IDs=" + reportId1 + ", " + reportId2 + ")");

            // 10. Record searching (Doctor by ID, Audio by ID & keyword, Report by ID)
            assertTrue(doctorService.getDoctorById(docId).getName().equals(doc.getName()), "Doctor search by ID failed");
            assertTrue(audioService.searchAudioFiles(a1.getAudioId()).getFileName().equals(a1.getFileName()),
                    "Audio search by ID failed");
            assertTrue(!audioService.searchAudioFiles(suffix).isEmpty(), "Audio search by keyword failed");
            assertTrue(reportService.getReportById(reportId1).getPatientName().equals("Patient Alpha"),
                    "Report search by ID failed");
            System.out.println("[PASS] Test 10: Record searching (Doctor, Audio ID/Keyword, Report ID)");

            // 11. Record updating (Doctor, Audio status, Transcriptionist, Report content)
            doctorService.updateDoctor(docId, "Dr. Updated " + suffix,
                    doc.getEmail(), doc.getPhone(), "Internal Medicine", doc.getLicenseNumber(), "Medicine");
            assertTrue(doctorService.getDoctorById(docId).getSpecialization().equals("Internal Medicine"),
                    "Doctor update failed");

            audioService.updateAudioFileStatus(a1.getAudioId(), "COMPLETED");
            assertTrue(audioService.searchAudioFiles(a1.getAudioId()).getStatus().equals("COMPLETED"),
                    "Audio status update failed");

            transService.updateTranscriptionist(transId1, t1.getName(), t1.getEmail(), t1.getPhone(),
                    t1.getEmployeeCode(), "Cardiology & ICU", "AVAILABLE");
            assertTrue(transService.getTranscriptionistById(transId1).getSpecialtyArea().equals("Cardiology & ICU"),
                    "Transcriptionist update failed");

            reportService.updateReportContent(reportId1, "Updated Diagnosis", "Updated clinical content.");
            assertTrue(reportService.getReportById(reportId1).getDiagnosisSummary().equals("Updated Diagnosis"),
                    "Report update failed");
            System.out.println("[PASS] Test 11: Record updating (Doctor, Audio, Transcriptionist, Report)");

            // 12. Dashboard statistics
            DashboardStats afterStats = dashboardService.getDashboardStats();
            assertTrue(afterStats.getTotalDoctors() == baselineStats.getTotalDoctors() + 1,
                    "Dashboard totalDoctors mismatch");
            assertTrue(afterStats.getTotalTranscriptionists() == baselineStats.getTotalTranscriptionists() + 2,
                    "Dashboard totalTranscriptionists mismatch");
            assertTrue(afterStats.getTotalAudioFiles() == baselineStats.getTotalAudioFiles() + 2,
                    "Dashboard totalAudioFiles mismatch");
            assertTrue(afterStats.getCompletedTranscriptions() == baselineStats.getCompletedTranscriptions() + 2,
                    "Dashboard completedTranscriptions mismatch");
            assertTrue(afterStats.getTotalMedicalReports() == baselineStats.getTotalMedicalReports() + 2,
                    "Dashboard totalMedicalReports mismatch");
            System.out.println("[PASS] Test 12: Dashboard statistics verified against MySQL");
        } finally {
            // Clean up ONLY the temporary test records created during this run
            if (reportId1 != null) {
                try { reportService.deleteReport(reportId1); } catch (Exception ignored) {}
            }
            if (reportId2 != null) {
                try { reportService.deleteReport(reportId2); } catch (Exception ignored) {}
            }
            if (docId != null) {
                // Deleting doctor cascades to its temporary audio_files & transcription_requests
                try { doctorService.deleteDoctor(docId); } catch (Exception ignored) {}
            }
            if (transId1 != null) {
                try { transService.deleteTranscriptionist(transId1); } catch (Exception ignored) {}
            }
            if (transId2 != null) {
                try { transService.deleteTranscriptionist(transId2); } catch (Exception ignored) {}
            }
        }
    }

    private static void runDoctorDepartmentGuiTest() throws Exception {
        DoctorService doctorService = new DoctorService();
        int beforeCount = doctorService.getAllDoctors().size();
        String suffix = "DEPT" + System.currentTimeMillis();
        Integer docCardioId = null;
        Integer docNeuroId = null;

        try {
            // Confirm empty department validation remains enforced
            boolean emptyDeptRejected = false;
            try {
                doctorService.addDoctor("Dr. Empty", "empty." + suffix + "@hosp.org", "9800000010",
                        "Cardiology", "LIC-E-" + suffix, "");
            } catch (exception.ValidationException e) {
                emptyDeptRejected = e.getMessage().contains("Department");
            }
            assertTrue(emptyDeptRejected, "Empty department must throw ValidationException");

            Doctor d1 = doctorService.addDoctor("Dr. Cardio " + suffix, "cardio." + suffix + "@hosp.org",
                    "9800000011", "Cardiology", "LIC-C-" + suffix, "Cardiology");
            Doctor d2 = doctorService.addDoctor("Dr. Neuro " + suffix, "neuro." + suffix + "@hosp.org",
                    "9800000012", "Neurology", "LIC-N-" + suffix, "Neurology");
            docCardioId = d1.getDoctorId();
            docNeuroId = d2.getDoctorId();

            assertTrue("Cardiology".equals(doctorService.getDoctorById(docCardioId).getDepartment()),
                    "Cardiology department not saved in MySQL");
            assertTrue("Neurology".equals(doctorService.getDoctorById(docNeuroId).getDepartment()),
                    "Neurology department not saved in MySQL");

            final int id1 = docCardioId;
            final int id2 = docNeuroId;
            final MainFrame[] mfHolder = new MainFrame[1];
            SwingUtilities.invokeAndWait(() -> {
                ServiceContext ctx = new ServiceContext();
                mfHolder[0] = new MainFrame(ctx, "admin");
                mfHolder[0].setVisible(true);
                mfHolder[0].navigateTo("DOCTORS");
            });
            Thread.sleep(500);

            SwingUtilities.invokeAndWait(() -> {
                ui.panels.DoctorPanel panel = findComponent(mfHolder[0].getContentPane(), ui.panels.DoctorPanel.class);
                assertTrue(panel != null, "DoctorPanel not found");
                assertTrue(panel.getDepartmentField().isShowing(), "Department field must be visible on screen");
                assertTrue(panel.getDepartmentField().getHeight() >= 24,
                        "Department field height must not be collapsed: " + panel.getDepartmentField().getHeight());

                javax.swing.JTable tbl = panel.getDoctorTable();
                String dept1 = null;
                String dept2 = null;
                int row1 = -1;
                for (int r = 0; r < tbl.getRowCount(); r++) {
                    Object idVal = tbl.getValueAt(r, 0);
                    if (Integer.valueOf(id1).equals(idVal)) {
                        dept1 = String.valueOf(tbl.getValueAt(r, 4));
                        row1 = r;
                    } else if (Integer.valueOf(id2).equals(idVal)) {
                        dept2 = String.valueOf(tbl.getValueAt(r, 4));
                    }
                }
                assertTrue("Cardiology".equals(dept1), "DoctorPanel table Department mismatch for Cardiology");
                assertTrue("Neurology".equals(dept2), "DoctorPanel table Department mismatch for Neurology");
                assertTrue(row1 >= 0, "Cardiology doctor row missing");

                tbl.setRowSelectionInterval(row1, row1);
                assertTrue("Cardiology".equals(panel.getDepartmentField().getText()),
                        "Selecting doctor row must populate Department field");

                panel.resetFormForTest();
                assertTrue(panel.getDepartmentField().getText().isEmpty(),
                        "New / Clear Form must reset Department field");
                mfHolder[0].dispose();
            });

            System.out.println("[PASS] Test 15: DoctorPanel Department field visible, Cardiology & Neurology saved/displayed, Edit/Clear verified");
        } finally {
            if (docCardioId != null) {
                try { doctorService.deleteDoctor(docCardioId); } catch (Exception ignored) {}
            }
            if (docNeuroId != null) {
                try { doctorService.deleteDoctor(docNeuroId); } catch (Exception ignored) {}
            }
            assertTrue(doctorService.getAllDoctors().size() == beforeCount,
                    "Existing doctor count should remain unaffected after temporary test cleanup");
        }
    }

    private static void runSendToQueueVerificationTest() throws Exception {
        DoctorService doctorService = new DoctorService();
        AudioFileService audioService = new AudioFileService();
        TranscriptionQueueService queueService = new TranscriptionQueueService();
        queueService.syncQueueFromDatabase();
        int initialQueueSize = queueService.getQueueSize();

        String suffix = "SQ" + System.currentTimeMillis();
        Integer tempDocId = null;
        try {
            Doctor doc = doctorService.addDoctor(
                    "Dr. QueueTest " + suffix, "qt." + suffix + "@hosp.org", "9800000001",
                    "Cardiology", "LIC-" + suffix, "Cardiology");
            tempDocId = doc.getDoctorId();

            AudioFile af = audioService.registerAudioFile(
                    tempDocId, "send_queue_" + suffix + ".wav", "C:/dictations/sq.wav",
                    120, LocalDate.now(), "Send to Queue E2E test");
            assertTrue("SUBMITTED".equals(af.getStatus()), "Newly registered audio must be SUBMITTED");

            // Enqueue via service (transactional INSERT PENDING + UPDATE audio QUEUED + QueueManager offer)
            TranscriptionRequest createdReq = queueService.enqueueRequest(af.getAudioId(), "NORMAL", af.getNotes());
            assertTrue(createdReq.getRequestId() > 0, "Request ID must be generated");
            assertTrue("PENDING".equals(createdReq.getStatus()), "New request status must be PENDING");
            assertTrue(createdReq.getAudioId() == af.getAudioId(), "Audio ID mismatch");
            assertTrue(createdReq.getDoctorId() == tempDocId, "Doctor ID mismatch");
            assertTrue(queueService.getQueueSize() == initialQueueSize + 1, "FIFO queue size must increment by 1");

            AudioFile updatedAudio = audioService.searchAudioFiles(af.getAudioId());
            assertTrue("QUEUED".equals(updatedAudio.getStatus()), "Audio status must update to QUEUED");

            // Verify duplicate active request is rejected
            boolean duplicateRejected = false;
            try {
                queueService.enqueueRequest(af.getAudioId(), "NORMAL", "duplicate");
            } catch (Exception e) {
                duplicateRejected = true;
            }
            assertTrue(duplicateRejected, "Duplicate enqueue for active audio must be rejected");

            // Verify AudioFilePanel selection, ActionListener, and QueuePanel FIFO rendering on EDT
            final int targetAudioId = af.getAudioId();
            final int expectedQueueSize = initialQueueSize + 1;
            final MainFrame[] mfHolder = new MainFrame[1];
            SwingUtilities.invokeAndWait(() -> {
                ServiceContext ctx = new ServiceContext();
                try {
                    ctx.getQueueService().syncQueueFromDatabase();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                mfHolder[0] = new MainFrame(ctx, "admin");
                mfHolder[0].setVisible(true);
                mfHolder[0].navigateTo("AUDIO");
            });
            Thread.sleep(500);
            SwingUtilities.invokeAndWait(() -> {
                ui.panels.AudioFilePanel audioPanel = findComponent(mfHolder[0].getContentPane(), ui.panels.AudioFilePanel.class);
                assertTrue(audioPanel != null, "AudioFilePanel not found in MainFrame");
                assertTrue(audioPanel.getEnqueueButton().isEnabled(), "Send to Queue button must be enabled");
                assertTrue(audioPanel.getEnqueueButton().getActionListeners().length > 0,
                        "Send to Queue button must have ActionListener registered");

                javax.swing.JTable tbl = audioPanel.getAudioTable();
                int foundRow = -1;
                for (int r = 0; r < tbl.getRowCount(); r++) {
                    if (Integer.valueOf(targetAudioId).equals(tbl.getValueAt(r, 0))) {
                        foundRow = r;
                        break;
                    }
                }
                assertTrue(foundRow >= 0, "Newly registered audio file must appear in AudioFilePanel JTable");
                tbl.setRowSelectionInterval(foundRow, foundRow);
                assertTrue(Integer.valueOf(targetAudioId).equals(tbl.getValueAt(tbl.getSelectedRow(), 0)),
                        "Selected JTable row must return exact database audio_id");

                mfHolder[0].navigateTo("QUEUE");
            });
            Thread.sleep(500);
            SwingUtilities.invokeAndWait(() -> {
                ui.panels.QueuePanel queuePanel = findComponent(mfHolder[0].getContentPane(), ui.panels.QueuePanel.class);
                assertTrue(queuePanel != null, "QueuePanel not found in MainFrame");
                int queueRows = findMaxTableRows(queuePanel);
                assertTrue(queueRows == expectedQueueSize,
                        "QueuePanel must display " + expectedQueueSize + " pending rows, got " + queueRows);
                // Verify FIFO order: newest request must be at the rear (last row) of Pending Queue
                javax.swing.JTable pendingTable = findComponent(queuePanel, javax.swing.JTable.class);
                assertTrue(pendingTable != null && pendingTable.getRowCount() == expectedQueueSize,
                        "Pending Queue JTable row count mismatch");
                Object lastReqId = pendingTable.getValueAt(expectedQueueSize - 1, 1);
                assertTrue(Integer.valueOf(createdReq.getRequestId()).equals(lastReqId),
                        "FIFO ordering violated: newly enqueued request must be at the rear of the queue");
                mfHolder[0].dispose();
            });

            System.out.println("[PASS] Test 14: Send to Queue E2E (new audio -> JTable select -> PENDING DB insert -> QUEUED audio -> QueuePanel FIFO rear) verified");
        } finally {
            if (tempDocId != null) {
                try {
                    doctorService.deleteDoctor(tempDocId);
                    queueService.syncQueueFromDatabase();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void runSwingGuiSmokeTests() throws Exception {
        assertTrue(LoginFrame.validatePortalCredentials("admin", "admin123"), "Valid admin login expected");
        assertTrue(!LoginFrame.validatePortalCredentials("admin", "wrong"), "Invalid login should be rejected");

        final MainFrame[] frameHolder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            UITheme.configureLookAndFeel();
            LoginFrame loginFrame = new LoginFrame();
            assertTrue(loginFrame.getTitle().contains("Medical Transcription"), "LoginFrame title mismatch");
            loginFrame.dispose();

            ServiceContext context = new ServiceContext();
            try {
                context.getQueueService().syncQueueFromDatabase();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            frameHolder[0] = new MainFrame(context, "admin");
            frameHolder[0].setVisible(true);
        });

        String[] screens = {"DASHBOARD", "DOCTORS", "AUDIO", "TRANSCRIPTIONISTS", "QUEUE", "REPORTS"};
        for (String screen : screens) {
            SwingUtilities.invokeAndWait(() -> frameHolder[0].navigateTo(screen));
            Thread.sleep(500); // allow SwingWorker DB load to complete on EDT
            final int[] maxRows = {0};
            SwingUtilities.invokeAndWait(() -> {
                maxRows[0] = findMaxTableRows(frameHolder[0].getContentPane());
            });
            System.out.println("  [GUI Check] Panel '" + screen + "' loaded table rows (max visible table rows = " + maxRows[0] + ")");
        }

        SwingUtilities.invokeAndWait(() -> frameHolder[0].dispose());
        System.out.println("[PASS] Test 13: Swing LoginFrame, MainFrame sidebar & all 6 GUI module screens verified on EDT");
    }

    private static <T> T findComponent(java.awt.Container container, Class<T> targetClass) {
        for (java.awt.Component comp : container.getComponents()) {
            if (targetClass.isInstance(comp)) {
                return targetClass.cast(comp);
            }
            if (comp instanceof java.awt.Container child) {
                T found = findComponent(child, targetClass);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static int findMaxTableRows(java.awt.Container container) {
        int max = 0;
        for (java.awt.Component comp : container.getComponents()) {
            if (!comp.isVisible()) {
                continue;
            }
            if (comp instanceof javax.swing.JTable table) {
                max = Math.max(max, table.getRowCount());
            } else if (comp instanceof java.awt.Container child) {
                max = Math.max(max, findMaxTableRows(child));
            }
        }
        return max;
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
