package ui.panels;

import model.AudioFile;
import model.MedicalReport;
import model.TranscriptionRequest;
import model.Transcriptionist;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Modal Form Dialog for creating a new Medical Report (from a Request or Audio File)
 * or updating an existing Medical Report's diagnosis and transcription content.
 */
public class MedicalReportDialog extends JDialog {

    private final ServiceContext context;
    private final Integer fixedRequestId;
    private final MedicalReport editingReport;
    private final Runnable onSaved;

    private JComboBox<String> sourceModeCombo;
    private JComboBox<RequestItem> requestCombo;
    private JComboBox<AudioItem> audioCombo;
    private JComboBox<TransItem> transCombo;

    private final JTextField patientNameField;
    private final JTextField patientAgeField;
    private final JComboBox<String> genderCombo;
    private final JTextField diagnosisField;
    private final JTextField dateField;
    private final JTextArea contentArea;
    private final JButton saveButton;

    public MedicalReportDialog(Component parent, ServiceContext context,
                               Integer fixedRequestId, MedicalReport editingReport, Runnable onSaved) {
        super(SwingUtilities.getWindowAncestor(parent),
                editingReport != null ? "Update Medical Report #" + editingReport.getReportId()
                        : "Create Medical Transcription Report",
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.fixedRequestId = fixedRequestId;
        this.editingReport = editingReport;
        this.onSaved = onSaved;

        setSize(580, 650);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20, 24, 18, 24));

        JLabel header = UITheme.createSectionHeader(editingReport != null
                ? "Edit Medical Report #" + editingReport.getReportId()
                : (fixedRequestId != null
                        ? "Complete Transcription & Create Report (Request #" + fixedRequestId + ")"
                        : "Create New Medical Transcription Report"));
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        patientNameField = UITheme.createTextField();
        patientAgeField = UITheme.createTextField();
        genderCombo = UITheme.createComboBox(new String[]{"Male", "Female", "Other"});
        diagnosisField = UITheme.createTextField();
        dateField = UITheme.createTextField();
        dateField.setText(LocalDate.now().toString());
        contentArea = UITheme.createTextArea(7);

        if (editingReport == null && fixedRequestId == null) {
            sourceModeCombo = UITheme.createComboBox(new String[]{
                    "From Transcription Request", "Directly from Audio File"
            });
            requestCombo = new JComboBox<>();
            UITheme.styleInputField(requestCombo);
            audioCombo = new JComboBox<>();
            UITheme.styleInputField(audioCombo);
            transCombo = new JComboBox<>();
            UITheme.styleInputField(transCombo);

            addRow(form, "Report Source", sourceModeCombo);
            addRow(form, "Transcription Request", requestCombo);
            addRow(form, "Audio File (Direct Mode)", audioCombo);
            addRow(form, "Transcriptionist (Direct Mode)", transCombo);

            sourceModeCombo.addActionListener(e -> updateSourceToggle());
            updateSourceToggle();
            loadSourceDropdowns();
        }

        addRow(form, "Patient Name *", patientNameField);

        JPanel ageGenderRow = new JPanel(new GridLayout(1, 2, 12, 0));
        ageGenderRow.setOpaque(false);
        ageGenderRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        ageGenderRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel ageBox = new JPanel();
        ageBox.setOpaque(false);
        ageBox.setLayout(new BoxLayout(ageBox, BoxLayout.Y_AXIS));
        ageBox.add(UITheme.createFieldLabel("Patient Age *"));
        ageBox.add(Box.createVerticalStrut(4));
        ageBox.add(patientAgeField);

        JPanel genderBox = new JPanel();
        genderBox.setOpaque(false);
        genderBox.setLayout(new BoxLayout(genderBox, BoxLayout.Y_AXIS));
        genderBox.add(UITheme.createFieldLabel("Gender *"));
        genderBox.add(Box.createVerticalStrut(4));
        genderBox.add(genderCombo);

        ageGenderRow.add(ageBox);
        ageGenderRow.add(genderBox);
        form.add(ageGenderRow);
        form.add(Box.createVerticalStrut(10));

        addRow(form, "Report Date (YYYY-MM-DD) *", dateField);
        addRow(form, "Diagnosis Summary *", diagnosisField);

        JLabel contentLbl = UITheme.createFieldLabel("Medical Transcription Content *");
        contentLbl.setAlignmentX(LEFT_ALIGNMENT);
        JScrollPane contentScroll = new JScrollPane(contentArea);
        contentScroll.setBorder(javax.swing.BorderFactory.createLineBorder(UITheme.BORDER_LIGHT, 1));
        contentScroll.setAlignmentX(LEFT_ALIGNMENT);
        contentScroll.setPreferredSize(new Dimension(500, 150));

        form.add(contentLbl);
        form.add(Box.createVerticalStrut(4));
        form.add(contentScroll);

        if (editingReport != null) {
            patientNameField.setText(editingReport.getPatientName());
            patientNameField.setEditable(false);
            patientAgeField.setText(String.valueOf(editingReport.getPatientAge()));
            patientAgeField.setEditable(false);
            genderCombo.setSelectedItem(editingReport.getPatientGender());
            genderCombo.setEnabled(false);
            dateField.setText(editingReport.getReportDate().toString());
            dateField.setEditable(false);
            diagnosisField.setText(editingReport.getDiagnosisSummary());
            contentArea.setText(editingReport.getTranscriptionContent());
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        saveButton = UITheme.createPrimaryButton(editingReport != null ? "Update Report" : "Save Report");
        saveButton.addActionListener(e -> submit());
        footer.add(cancelBtn);
        footer.add(saveButton);

        root.add(new JScrollPane(form) {{
            setBorder(null);
            getViewport().setBackground(Color.WHITE);
        }}, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel form, String label, Component comp) {
        JLabel lbl = UITheme.createFieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        if (comp instanceof javax.swing.JComponent jc) {
            jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            jc.setAlignmentX(LEFT_ALIGNMENT);
        }
        form.add(lbl);
        form.add(Box.createVerticalStrut(4));
        form.add(comp);
        form.add(Box.createVerticalStrut(10));
    }

    private void updateSourceToggle() {
        boolean fromReq = sourceModeCombo.getSelectedIndex() == 0;
        requestCombo.setEnabled(fromReq);
        audioCombo.setEnabled(!fromReq);
        transCombo.setEnabled(!fromReq);
    }

    private void loadSourceDropdowns() {
        SwingWorker<SourceLists, Void> worker = new SwingWorker<>() {
            @Override
            protected SourceLists doInBackground() throws Exception {
                List<TranscriptionRequest> requests = context.getQueueService().getAllRequests();
                List<AudioFile> audios = context.getAudioFileService().getAllAudioFiles();
                List<Transcriptionist> staff = context.getTranscriptionistService().getAllTranscriptionists();
                return new SourceLists(requests, audios, staff);
            }

            @Override
            protected void done() {
                try {
                    SourceLists lists = get();
                    requestCombo.removeAllItems();
                    for (TranscriptionRequest r : lists.requests) {
                        if (!"COMPLETED".equalsIgnoreCase(r.getStatus())
                                && !"CANCELLED".equalsIgnoreCase(r.getStatus())) {
                            requestCombo.addItem(new RequestItem(r));
                        }
                    }
                    audioCombo.removeAllItems();
                    for (AudioFile af : lists.audios) {
                        audioCombo.addItem(new AudioItem(af));
                    }
                    transCombo.removeAllItems();
                    transCombo.addItem(new TransItem(null, "-- Unassigned / Optional --"));
                    for (Transcriptionist t : lists.staff) {
                        transCombo.addItem(new TransItem(t.getTranscriptionistId(), t.getName()));
                    }
                } catch (Exception ex) {
                    UITheme.showError(MedicalReportDialog.this, "Failed to load dropdown options: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void submit() {
        String patientName = patientNameField.getText();
        String gender = (String) genderCombo.getSelectedItem();
        String diagnosis = diagnosisField.getText();
        String content = contentArea.getText();

        int age;
        try {
            age = Integer.parseInt(patientAgeField.getText().trim());
        } catch (NumberFormatException ex) {
            UITheme.showError(this, "Patient age must be a valid integer.");
            return;
        }

        LocalDate reportDate;
        try {
            reportDate = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            UITheme.showError(this, "Report date must be in YYYY-MM-DD format.");
            return;
        }

        saveButton.setEnabled(false);
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                if (editingReport != null) {
                    context.getReportService().updateReportContent(editingReport.getReportId(), diagnosis, content);
                    return "Medical Report #" + editingReport.getReportId() + " updated successfully.";
                }

                if (fixedRequestId != null) {
                    MedicalReport created = context.getReportService().createReportForRequest(
                            fixedRequestId, patientName, age, gender, diagnosis, content, reportDate);
                    context.getQueueService().syncQueueFromDatabase();
                    return "Medical Report #" + created.getReportId() + " created for Request #" + fixedRequestId + ".";
                }

                boolean fromRequest = sourceModeCombo.getSelectedIndex() == 0;
                if (fromRequest) {
                    RequestItem reqItem = (RequestItem) requestCombo.getSelectedItem();
                    if (reqItem == null) {
                        throw new IllegalStateException("No active transcription request selected.");
                    }
                    MedicalReport created = context.getReportService().createReportForRequest(
                            reqItem.request.getRequestId(), patientName, age, gender, diagnosis, content, reportDate);
                    context.getQueueService().syncQueueFromDatabase();
                    return "Medical Report #" + created.getReportId()
                            + " created for Request #" + reqItem.request.getRequestId() + ".";
                } else {
                    AudioItem audioItem = (AudioItem) audioCombo.getSelectedItem();
                    if (audioItem == null) {
                        throw new IllegalStateException("No audio file selected.");
                    }
                    TransItem transItem = (TransItem) transCombo.getSelectedItem();
                    Integer transId = transItem != null ? transItem.id : null;
                    MedicalReport created = context.getReportService().createReportForAudio(
                            audioItem.audio.getAudioId(), transId, patientName, age, gender,
                            diagnosis, content, reportDate);
                    return "Medical Report #" + created.getReportId()
                            + " created for Audio #" + audioItem.audio.getAudioId() + ".";
                }
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                try {
                    String msg = get();
                    UITheme.showSuccess(MedicalReportDialog.this, msg);
                    dispose();
                    if (onSaved != null) {
                        onSaved.run();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(MedicalReportDialog.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private record SourceLists(
            List<TranscriptionRequest> requests,
            List<AudioFile> audios,
            List<Transcriptionist> staff
    ) {
    }

    private static class RequestItem {
        private final TranscriptionRequest request;

        RequestItem(TranscriptionRequest request) {
            this.request = request;
        }

        @Override
        public String toString() {
            return "Req #" + request.getRequestId() + " (" + request.getStatus() + ") - "
                    + (request.getAudioFileName() != null ? request.getAudioFileName() : "Audio #" + request.getAudioId());
        }
    }

    private static class AudioItem {
        private final AudioFile audio;

        AudioItem(AudioFile audio) {
            this.audio = audio;
        }

        @Override
        public String toString() {
            return "Audio #" + audio.getAudioId() + " - " + audio.getFileName() + " (" + audio.getStatus() + ")";
        }
    }

    private static class TransItem {
        private final Integer id;
        private final String label;

        TransItem(Integer id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return id == null ? label : id + " - " + label;
        }
    }
}
