package ui.panels;

import model.AudioFile;
import model.Doctor;
import model.TranscriptionRequest;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Audio File Management screen with JTable, overloaded ID/Keyword search,
 * metadata registration form, status updater, and direct Queue enqueue action.
 */
public class AudioFilePanel extends JPanel implements RefreshablePanel {

    private static final String[] STATUS_OPTIONS = {"SUBMITTED", "QUEUED", "IN_PROGRESS", "COMPLETED", "CANCELLED"};

    private final ServiceContext context;
    private final Runnable onQueueChanged;

    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable audioTable;

    private final JComboBox<DoctorItem> doctorCombo;
    private final JTextField fileNameField;
    private final JTextField filePathField;
    private final JTextField durationField;
    private final JTextField dateField;
    private final JTextField notesField;
    private final JButton registerButton;

    private final JLabel selectedAudioLabel;
    private final JComboBox<String> statusCombo;
    private final JButton updateStatusButton;
    private final JButton enqueueButton;

    private List<AudioFile> loadedAudioFiles = new ArrayList<>();
    private Integer selectedAudioId = null;
    private String selectedAudioFileName = "";
    private String selectedAudioStatus = "";
    private String selectedAudioNotes = "";

    public AudioFilePanel(ServiceContext context, Runnable onQueueChanged) {
        this.context = context;
        this.onQueueChanged = onQueueChanged;

        setLayout(new BorderLayout(16, 0));
        setBackground(UITheme.CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Left/Center Table Card
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 12));

        JPanel searchBar = new JPanel(new BorderLayout(10, 0));
        searchBar.setOpaque(false);
        searchField = UITheme.createTextField();
        searchField.setToolTipText("Search by Audio ID or keyword (filename, doctor, status)");

        JPanel searchBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBtns.setOpaque(false);
        JButton searchBtn = UITheme.createPrimaryButton("Search");
        JButton resetBtn = UITheme.createSecondaryButton("Show All");
        searchBtns.add(searchBtn);
        searchBtns.add(resetBtn);

        searchBar.add(UITheme.createFieldLabel("Search Audio:"), BorderLayout.WEST);
        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(searchBtns, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Filename", "File Path", "Doctor", "Duration(s)", "Date", "Status", "Notes"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        audioTable = new JTable(tableModel);
        UITheme.styleTable(audioTable);
        audioTable.getColumnModel().getColumn(0).setPreferredWidth(42);
        audioTable.getColumnModel().getColumn(4).setPreferredWidth(75);
        audioTable.getColumnModel().getColumn(6).setCellRenderer(UITheme.createStatusBadgeRenderer());
        audioTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        tableCard.add(searchBar, BorderLayout.NORTH);
        tableCard.add(UITheme.wrapTable(audioTable), BorderLayout.CENTER);

        // Right Form & Actions Card
        JPanel rightCard = UITheme.createCardPanel();
        rightCard.setPreferredSize(new Dimension(365, 0));
        rightCard.setLayout(new BorderLayout(0, 10));

        rightCard.add(UITheme.createSectionHeader("Register Audio Dictation"), BorderLayout.NORTH);

        JPanel formBody = new JPanel();
        formBody.setBackground(Color.WHITE);
        formBody.setLayout(new BoxLayout(formBody, BoxLayout.Y_AXIS));

        doctorCombo = new JComboBox<>();
        UITheme.styleInputField(doctorCombo);
        doctorCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        doctorCombo.setAlignmentX(LEFT_ALIGNMENT);

        fileNameField = UITheme.createTextField();
        filePathField = UITheme.createTextField();
        durationField = UITheme.createTextField();
        durationField.setText("180");
        dateField = UITheme.createTextField();
        dateField.setText(LocalDate.now().toString());
        notesField = UITheme.createTextField();

        JLabel docLbl = UITheme.createFieldLabel("Submitting Doctor *");
        docLbl.setAlignmentX(LEFT_ALIGNMENT);
        formBody.add(docLbl);
        formBody.add(Box.createVerticalStrut(4));
        formBody.add(doctorCombo);
        formBody.add(Box.createVerticalStrut(8));

        addLabeledField(formBody, "Audio Filename *", fileNameField);

        JLabel pathLbl = UITheme.createFieldLabel("Audio File Path *");
        pathLbl.setAlignmentX(LEFT_ALIGNMENT);
        JPanel pathRow = new JPanel(new BorderLayout(6, 0));
        pathRow.setOpaque(false);
        pathRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        pathRow.setAlignmentX(LEFT_ALIGNMENT);
        JButton browseBtn = UITheme.createSecondaryButton("Browse");
        browseBtn.addActionListener(e -> chooseAudioFile());
        pathRow.add(filePathField, BorderLayout.CENTER);
        pathRow.add(browseBtn, BorderLayout.EAST);

        formBody.add(pathLbl);
        formBody.add(Box.createVerticalStrut(4));
        formBody.add(pathRow);
        formBody.add(Box.createVerticalStrut(8));

        addLabeledField(formBody, "Duration (Seconds) *", durationField);
        addLabeledField(formBody, "Recorded Date (YYYY-MM-DD) *", dateField);
        addLabeledField(formBody, "Notes (Optional)", notesField);

        registerButton = UITheme.createPrimaryButton("Register Audio File");
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        registerButton.setAlignmentX(LEFT_ALIGNMENT);
        formBody.add(registerButton);

        JScrollPane formScroll = new JScrollPane(formBody);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(Color.WHITE);
        formScroll.getVerticalScrollBar().setUnitIncrement(12);

        // Selected Audio Actions Box (always visible and enabled so user gets clear feedback)
        JPanel actionBox = new JPanel();
        actionBox.setOpaque(false);
        actionBox.setLayout(new BoxLayout(actionBox, BoxLayout.Y_AXIS));
        actionBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT),
                new EmptyBorder(12, 0, 0, 0)
        ));

        selectedAudioLabel = new JLabel("Select a row to update status or send to queue");
        selectedAudioLabel.setFont(UITheme.FONT_SMALL);
        selectedAudioLabel.setForeground(UITheme.TEXT_MUTED);
        selectedAudioLabel.setAlignmentX(LEFT_ALIGNMENT);

        statusCombo = UITheme.createComboBox(STATUS_OPTIONS);
        statusCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        statusCombo.setAlignmentX(LEFT_ALIGNMENT);

        JPanel actionBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        actionBtns.setOpaque(false);
        actionBtns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        actionBtns.setAlignmentX(LEFT_ALIGNMENT);
        updateStatusButton = UITheme.createSecondaryButton("Update Status");
        enqueueButton = UITheme.createAccentButton("Send to Queue");
        actionBtns.add(updateStatusButton);
        actionBtns.add(enqueueButton);

        actionBox.add(UITheme.createSectionHeader("Selected File Actions"));
        actionBox.add(Box.createVerticalStrut(4));
        actionBox.add(selectedAudioLabel);
        actionBox.add(Box.createVerticalStrut(8));
        actionBox.add(statusCombo);
        actionBox.add(Box.createVerticalStrut(8));
        actionBox.add(actionBtns);

        rightCard.add(formScroll, BorderLayout.CENTER);
        rightCard.add(actionBox, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
        add(rightCard, BorderLayout.EAST);

        // Listeners
        searchBtn.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        registerButton.addActionListener(e -> registerAudioFile());
        updateStatusButton.addActionListener(e -> updateSelectedStatus());
        enqueueButton.addActionListener(e -> enqueueSelectedAudio());
    }

    private void addLabeledField(JPanel panel, String label, JTextField field) {
        JLabel lbl = UITheme.createFieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        panel.add(field);
        panel.add(Box.createVerticalStrut(8));
    }

    private void chooseAudioFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Dictation Audio File");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            fileNameField.setText(file.getName());
            filePathField.setText(file.getAbsolutePath());
        }
    }

    @Override
    public void refreshData() {
        refreshDataAndSelect(null);
    }

    private void refreshDataAndSelect(Integer audioIdToSelect) {
        SwingWorker<AudioLoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected AudioLoadResult doInBackground() throws Exception {
                List<AudioFile> files = context.getAudioFileService().getAllAudioFiles();
                List<Doctor> doctors = context.getDoctorService().getAllDoctors();
                return new AudioLoadResult(files, doctors);
            }

            @Override
            protected void done() {
                try {
                    AudioLoadResult res = get();
                    populateTable(res.files);
                    doctorCombo.removeAllItems();
                    for (Doctor d : res.doctors) {
                        doctorCombo.addItem(new DoctorItem(d.getDoctorId(), d.getName()));
                    }
                    if (audioIdToSelect != null) {
                        selectRowByAudioId(audioIdToSelect);
                    } else {
                        clearRowSelection();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(AudioFilePanel.this, "Failed to load audio files: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void selectRowByAudioId(int targetAudioId) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            Object val = tableModel.getValueAt(i, 0);
            if (val instanceof Integer id && id == targetAudioId) {
                int viewRow = audioTable.convertRowIndexToView(i);
                audioTable.setRowSelectionInterval(viewRow, viewRow);
                audioTable.scrollRectToVisible(audioTable.getCellRect(viewRow, 0, true));
                onRowSelected();
                return;
            }
        }
        clearRowSelection();
    }

    private void performSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            refreshData();
            return;
        }
        SwingWorker<List<AudioFile>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<AudioFile> doInBackground() throws Exception {
                if (query.matches("\\d+")) {
                    List<AudioFile> single = new ArrayList<>();
                    single.add(context.getAudioFileService().searchAudioFiles(Integer.parseInt(query)));
                    return single;
                }
                return context.getAudioFileService().searchAudioFiles(query);
            }

            @Override
            protected void done() {
                try {
                    List<AudioFile> results = get();
                    populateTable(results);
                    clearRowSelection();
                    if (results.isEmpty()) {
                        UITheme.showWarning(AudioFilePanel.this, "No audio files matched '" + query + "'.");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(AudioFilePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void registerAudioFile() {
        DoctorItem selectedDoc = (DoctorItem) doctorCombo.getSelectedItem();
        if (selectedDoc == null) {
            UITheme.showWarning(this, "Please add a Doctor first before registering an audio file.");
            return;
        }

        int duration;
        try {
            duration = Integer.parseInt(durationField.getText().trim());
        } catch (NumberFormatException ex) {
            UITheme.showError(this, "Duration must be a valid integer (seconds).");
            return;
        }

        LocalDate recordedDate;
        try {
            recordedDate = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            UITheme.showError(this, "Date must be in YYYY-MM-DD format.");
            return;
        }

        String fileName = fileNameField.getText();
        String filePath = filePathField.getText();
        String notes = notesField.getText();

        registerButton.setEnabled(false);
        SwingWorker<AudioFile, Void> worker = new SwingWorker<>() {
            @Override
            protected AudioFile doInBackground() throws Exception {
                return context.getAudioFileService().registerAudioFile(
                        selectedDoc.id, fileName, filePath, duration, recordedDate, notes);
            }

            @Override
            protected void done() {
                registerButton.setEnabled(true);
                try {
                    AudioFile saved = get();
                    UITheme.showSuccess(AudioFilePanel.this,
                            "Audio File '" + saved.getFileName() + "' registered (ID: " + saved.getAudioId() + ").");
                    fileNameField.setText("");
                    filePathField.setText("");
                    notesField.setText("");
                    refreshDataAndSelect(saved.getAudioId());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(AudioFilePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void updateSelectedStatus() {
        Integer audioId = captureSelectedAudioId();
        if (audioId == null) {
            UITheme.showWarning(this, "Please select an audio file row from the table before updating status.");
            return;
        }
        String newStatus = (String) statusCombo.getSelectedItem();
        updateStatusButton.setEnabled(false);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                context.getAudioFileService().updateAudioFileStatus(audioId, newStatus);
                return null;
            }

            @Override
            protected void done() {
                updateStatusButton.setEnabled(true);
                try {
                    get();
                    UITheme.showSuccess(AudioFilePanel.this,
                            "Audio ID " + audioId + " status updated to " + newStatus + ".");
                    refreshDataAndSelect(audioId);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(AudioFilePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    /**
     * Captures the selected audio file's database ID and enqueues a PENDING request
     * into MySQL and the FIFO QueueManager.
     */
    public void enqueueSelectedAudio() {
        System.out.println("[AudioFilePanel] Send to Queue clicked. viewSelectedRow=" + audioTable.getSelectedRow());
        Integer audioId = captureSelectedAudioId();
        if (audioId == null) {
            UITheme.showWarning(this, "Please select an audio file from the table before clicking Send to Queue.");
            return;
        }

        String fileName = selectedAudioFileName;
        String currentStatus = selectedAudioStatus;
        String notes = selectedAudioNotes;
        System.out.println("[AudioFilePanel] Captured audio_id=" + audioId
                + ", fileName=" + fileName + ", status=" + currentStatus);

        if ("COMPLETED".equalsIgnoreCase(currentStatus)) {
            UITheme.showError(this,
                    "Cannot send to queue: Audio file '" + fileName + "' (ID: " + audioId + ") is already COMPLETED.");
            return;
        }
        if ("QUEUED".equalsIgnoreCase(currentStatus)) {
            UITheme.showWarning(this,
                    "Audio file '" + fileName + "' (ID: " + audioId + ") is already QUEUED in the FIFO queue.");
            return;
        }
        if ("IN_PROGRESS".equalsIgnoreCase(currentStatus)) {
            UITheme.showWarning(this,
                    "Audio file '" + fileName + "' (ID: " + audioId + ") is already IN_PROGRESS.");
            return;
        }
        if ("CANCELLED".equalsIgnoreCase(currentStatus)) {
            UITheme.showError(this,
                    "Cannot send to queue: Audio file '" + fileName + "' (ID: " + audioId + ") has status CANCELLED.");
            return;
        }

        enqueueButton.setEnabled(false);
        SwingWorker<TranscriptionRequest, Void> worker = new SwingWorker<>() {
            @Override
            protected TranscriptionRequest doInBackground() throws Exception {
                return context.getQueueService().enqueueRequest(audioId, "NORMAL", notes);
            }

            @Override
            protected void done() {
                enqueueButton.setEnabled(true);
                try {
                    TranscriptionRequest req = get();
                    String resolvedName = req.getAudioFileName() != null ? req.getAudioFileName() : fileName;
                    System.out.println("[AudioFilePanel] Enqueue succeeded -> request_id=" + req.getRequestId()
                            + ", refreshing AudioFilePanel & QueuePanel.");
                    refreshDataAndSelect(audioId);
                    onQueueChanged.run();
                    UITheme.showSuccess(AudioFilePanel.this,
                            "Audio file '" + resolvedName + "' (Audio ID: " + audioId + ") added to FIFO Queue!\n"
                                    + "Queue Request ID: " + req.getRequestId() + "\n"
                                    + "Request Status: " + req.getStatus());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    System.err.println("[AudioFilePanel] Enqueue failed: " + cause.getMessage());
                    cause.printStackTrace(System.err);
                    UITheme.showError(AudioFilePanel.this, "Failed to send to queue: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private Integer captureSelectedAudioId() {
        int viewRow = audioTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = audioTable.convertRowIndexToModel(viewRow);
        Object idObj = tableModel.getValueAt(modelRow, 0);
        if (idObj instanceof Number num) {
            int id = num.intValue();
            selectedAudioId = id;
            selectedAudioFileName = String.valueOf(tableModel.getValueAt(modelRow, 1));
            selectedAudioStatus = String.valueOf(tableModel.getValueAt(modelRow, 6));
            selectedAudioNotes = String.valueOf(tableModel.getValueAt(modelRow, 7));
            return id;
        }
        return null;
    }

    private void populateTable(List<AudioFile> files) {
        this.loadedAudioFiles = files != null ? new ArrayList<>(files) : new ArrayList<>();
        tableModel.setRowCount(0);
        for (AudioFile af : this.loadedAudioFiles) {
            tableModel.addRow(new Object[]{
                    af.getAudioId(),
                    af.getFileName(),
                    af.getFilePath(),
                    af.getDoctorName() != null ? af.getDoctorName() : "Doc #" + af.getDoctorId(),
                    af.getDurationSeconds(),
                    af.getRecordedDate(),
                    af.getStatus(),
                    af.getNotes() == null ? "" : af.getNotes()
            });
        }
    }

    private void onRowSelected() {
        int viewRow = audioTable.getSelectedRow();
        if (viewRow < 0) {
            clearRowSelection();
            return;
        }
        int modelRow = audioTable.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < loadedAudioFiles.size()) {
            AudioFile af = loadedAudioFiles.get(modelRow);
            selectedAudioId = af.getAudioId();
            selectedAudioFileName = af.getFileName();
            selectedAudioStatus = af.getStatus();
            selectedAudioNotes = af.getNotes() == null ? "" : af.getNotes();
        } else {
            selectedAudioId = (Integer) tableModel.getValueAt(modelRow, 0);
            selectedAudioFileName = String.valueOf(tableModel.getValueAt(modelRow, 1));
            selectedAudioStatus = String.valueOf(tableModel.getValueAt(modelRow, 6));
            selectedAudioNotes = String.valueOf(tableModel.getValueAt(modelRow, 7));
        }

        selectedAudioLabel.setText("Selected: Audio #" + selectedAudioId + " (" + selectedAudioFileName + " - " + selectedAudioStatus + ")");
        selectedAudioLabel.setForeground(UITheme.TEXT_PRIMARY);
        statusCombo.setSelectedItem(selectedAudioStatus);
    }

    private void clearRowSelection() {
        selectedAudioId = null;
        selectedAudioFileName = "";
        selectedAudioStatus = "";
        selectedAudioNotes = "";
        audioTable.clearSelection();
        selectedAudioLabel.setText("Select a row to update status or send to queue");
        selectedAudioLabel.setForeground(UITheme.TEXT_MUTED);
    }

    /**
     * Exposes JTable and Send to Queue button for automated GUI verification tests.
     */
    public JTable getAudioTable() {
        return audioTable;
    }

    public JButton getEnqueueButton() {
        return enqueueButton;
    }

    private record AudioLoadResult(List<AudioFile> files, List<Doctor> doctors) {
    }

    private static class DoctorItem {
        private final int id;
        private final String name;

        DoctorItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return id + " - " + name;
        }
    }
}
