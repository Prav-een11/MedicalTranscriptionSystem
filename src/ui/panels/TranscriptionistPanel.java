package ui.panels;

import model.TranscriptionRequest;
import model.Transcriptionist;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Transcriptionist Management screen with JTable listing, search, Add/Update/Delete form,
 * availability status control, and request assignment dialog.
 */
public class TranscriptionistPanel extends JPanel implements RefreshablePanel {

    private static final String[] AVAILABILITY_OPTIONS = {"AVAILABLE", "BUSY", "ON_LEAVE"};

    private final ServiceContext context;
    private final Runnable onQueueChanged;

    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable transTable;

    private final JLabel formTitleLabel;
    private final JTextField nameField;
    private final JTextField emailField;
    private final JTextField phoneField;
    private final JTextField empCodeField;
    private final JTextField specialtyField;
    private final JComboBox<String> availabilityCombo;
    private final JButton saveButton;
    private final JButton assignButton;
    private final JButton deleteButton;

    private Integer editingTransId = null;

    public TranscriptionistPanel(ServiceContext context, Runnable onQueueChanged) {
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
        searchField.setToolTipText("Search by ID, Name, Employee Code, Specialty or Availability");

        JPanel searchBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBtns.setOpaque(false);
        JButton searchBtn = UITheme.createPrimaryButton("Search");
        JButton resetBtn = UITheme.createSecondaryButton("Show All");
        searchBtns.add(searchBtn);
        searchBtns.add(resetBtn);

        searchBar.add(UITheme.createFieldLabel("Find Staff:"), BorderLayout.WEST);
        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(searchBtns, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Name", "Emp Code", "Specialty Area", "Availability", "Email", "Phone"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        transTable = new JTable(tableModel);
        UITheme.styleTable(transTable);
        transTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        transTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createStatusBadgeRenderer());
        transTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelection();
            }
        });

        tableCard.add(searchBar, BorderLayout.NORTH);
        tableCard.add(UITheme.wrapTable(transTable), BorderLayout.CENTER);

        // Right Form Card
        JPanel formCard = UITheme.createCardPanel();
        formCard.setPreferredSize(new Dimension(345, 0));
        formCard.setLayout(new BorderLayout(0, 12));

        formTitleLabel = UITheme.createSectionHeader("Add Transcriptionist");
        formCard.add(formTitleLabel, BorderLayout.NORTH);

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setOpaque(false);
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));

        nameField = UITheme.createTextField();
        emailField = UITheme.createTextField();
        phoneField = UITheme.createTextField();
        empCodeField = UITheme.createTextField();
        specialtyField = UITheme.createTextField();
        availabilityCombo = UITheme.createComboBox(AVAILABILITY_OPTIONS);
        availabilityCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        availabilityCombo.setAlignmentX(LEFT_ALIGNMENT);

        addLabeledField(fieldsPanel, "Full Name *", nameField);
        addLabeledField(fieldsPanel, "Email Address *", emailField);
        addLabeledField(fieldsPanel, "Phone Number *", phoneField);
        addLabeledField(fieldsPanel, "Employee Code *", empCodeField);
        addLabeledField(fieldsPanel, "Specialty Area *", specialtyField);

        JLabel availLbl = UITheme.createFieldLabel("Availability Status *");
        availLbl.setAlignmentX(LEFT_ALIGNMENT);
        fieldsPanel.add(availLbl);
        fieldsPanel.add(Box.createVerticalStrut(4));
        fieldsPanel.add(availabilityCombo);
        fieldsPanel.add(Box.createVerticalGlue());

        JPanel btnPanel = new JPanel(new GridLayout(4, 1, 0, 8));
        btnPanel.setOpaque(false);
        saveButton = UITheme.createPrimaryButton("Add Transcriptionist");
        assignButton = UITheme.createAccentButton("Assign Pending Request");
        JButton clearButton = UITheme.createSecondaryButton("New / Clear Form");
        deleteButton = UITheme.createDangerButton("Delete Selected");
        assignButton.setEnabled(false);
        deleteButton.setEnabled(false);

        btnPanel.add(saveButton);
        btnPanel.add(assignButton);
        btnPanel.add(clearButton);
        btnPanel.add(deleteButton);

        formCard.add(fieldsPanel, BorderLayout.CENTER);
        formCard.add(btnPanel, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
        add(formCard, BorderLayout.EAST);

        // Listeners
        searchBtn.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        saveButton.addActionListener(e -> saveOrUpdate());
        assignButton.addActionListener(e -> openAssignRequestDialog());
        clearButton.addActionListener(e -> resetForm());
        deleteButton.addActionListener(e -> deleteSelected());
    }

    private void addLabeledField(JPanel panel, String label, JTextField field) {
        JLabel lbl = UITheme.createFieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        panel.add(field);
        panel.add(Box.createVerticalStrut(10));
    }

    @Override
    public void refreshData() {
        SwingWorker<List<Transcriptionist>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Transcriptionist> doInBackground() throws Exception {
                return context.getTranscriptionistService().getAllTranscriptionists();
            }

            @Override
            protected void done() {
                try {
                    populateTable(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, "Failed to load transcriptionists: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void performSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            refreshData();
            return;
        }
        SwingWorker<List<Transcriptionist>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Transcriptionist> doInBackground() throws Exception {
                if (query.matches("\\d+")) {
                    List<Transcriptionist> single = new ArrayList<>();
                    single.add(context.getTranscriptionistService().getTranscriptionistById(Integer.parseInt(query)));
                    return single;
                }
                String lower = query.toLowerCase();
                List<Transcriptionist> filtered = new ArrayList<>();
                for (Transcriptionist t : context.getTranscriptionistService().getAllTranscriptionists()) {
                    if (t.getName().toLowerCase().contains(lower)
                            || t.getEmployeeCode().toLowerCase().contains(lower)
                            || t.getSpecialtyArea().toLowerCase().contains(lower)
                            || t.getAvailabilityStatus().toLowerCase().contains(lower)) {
                        filtered.add(t);
                    }
                }
                return filtered;
            }

            @Override
            protected void done() {
                try {
                    List<Transcriptionist> results = get();
                    populateTable(results);
                    if (results.isEmpty()) {
                        UITheme.showWarning(TranscriptionistPanel.this, "No transcriptionists matched '" + query + "'.");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void saveOrUpdate() {
        String name = nameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        String code = empCodeField.getText();
        String specialty = specialtyField.getText();
        String availability = (String) availabilityCombo.getSelectedItem();
        Integer targetId = editingTransId;

        saveButton.setEnabled(false);
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                if (targetId == null) {
                    Transcriptionist created = context.getTranscriptionistService().addTranscriptionist(
                            name, email, phone, code, specialty, availability);
                    return "Transcriptionist '" + created.getName() + "' added (ID: "
                            + created.getTranscriptionistId() + ").";
                } else {
                    context.getTranscriptionistService().updateTranscriptionist(
                            targetId, name, email, phone, code, specialty, availability);
                    return "Transcriptionist ID " + targetId + " updated successfully.";
                }
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                try {
                    String msg = get();
                    UITheme.showSuccess(TranscriptionistPanel.this, msg);
                    resetForm();
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void openAssignRequestDialog() {
        if (editingTransId == null) {
            return;
        }
        int transId = editingTransId;
        String transName = nameField.getText().trim();

        SwingWorker<List<TranscriptionRequest>, Void> loader = new SwingWorker<>() {
            @Override
            protected List<TranscriptionRequest> doInBackground() throws Exception {
                context.getQueueService().syncQueueFromDatabase();
                return context.getQueueService().getPendingQueueSnapshot();
            }

            @Override
            protected void done() {
                try {
                    List<TranscriptionRequest> pending = get();
                    if (pending.isEmpty()) {
                        UITheme.showWarning(TranscriptionistPanel.this,
                                "There are no PENDING transcription requests in the queue.");
                        return;
                    }
                    RequestChoice[] choices = pending.stream()
                            .map(RequestChoice::new)
                            .toArray(RequestChoice[]::new);
                    RequestChoice chosen = (RequestChoice) JOptionPane.showInputDialog(
                            TranscriptionistPanel.this,
                            "Select a pending request to assign to " + transName + ":",
                            "Assign Transcription Request",
                            JOptionPane.PLAIN_MESSAGE,
                            null,
                            choices,
                            choices[0]);

                    if (chosen != null) {
                        assignRequestWorker(chosen.request.getRequestId(), transId);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, cause.getMessage());
                }
            }
        };
        loader.execute();
    }

    private void assignRequestWorker(int requestId, int transId) {
        SwingWorker<TranscriptionRequest, Void> worker = new SwingWorker<>() {
            @Override
            protected TranscriptionRequest doInBackground() throws Exception {
                return context.getQueueService().assignRequestToTranscriptionist(requestId, transId);
            }

            @Override
            protected void done() {
                try {
                    TranscriptionRequest req = get();
                    UITheme.showSuccess(TranscriptionistPanel.this,
                            "Request #" + req.getRequestId() + " assigned to "
                                    + req.getTranscriptionistName() + " (Status: " + req.getStatus() + ").");
                    refreshData();
                    onQueueChanged.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void deleteSelected() {
        if (editingTransId == null) {
            return;
        }
        int idToDelete = editingTransId;
        String name = nameField.getText().trim();
        if (!UITheme.confirmAction(this,
                "Delete Transcriptionist '" + name + "' (ID: " + idToDelete + ")?",
                "Confirm Deletion")) {
            return;
        }

        deleteButton.setEnabled(false);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                context.getTranscriptionistService().deleteTranscriptionist(idToDelete);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UITheme.showSuccess(TranscriptionistPanel.this, "Transcriptionist ID " + idToDelete + " deleted.");
                    resetForm();
                    refreshData();
                } catch (Exception ex) {
                    deleteButton.setEnabled(true);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(TranscriptionistPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void populateTable(List<Transcriptionist> list) {
        tableModel.setRowCount(0);
        for (Transcriptionist t : list) {
            tableModel.addRow(new Object[]{
                    t.getTranscriptionistId(),
                    t.getName(),
                    t.getEmployeeCode(),
                    t.getSpecialtyArea(),
                    t.getAvailabilityStatus(),
                    t.getEmail(),
                    t.getPhone()
            });
        }
    }

    private void populateFormFromSelection() {
        int row = transTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        editingTransId = (Integer) tableModel.getValueAt(row, 0);
        nameField.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        empCodeField.setText(String.valueOf(tableModel.getValueAt(row, 2)));
        specialtyField.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        availabilityCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(row, 4)));
        emailField.setText(String.valueOf(tableModel.getValueAt(row, 5)));
        phoneField.setText(String.valueOf(tableModel.getValueAt(row, 6)));

        formTitleLabel.setText("Edit Transcriptionist #" + editingTransId);
        saveButton.setText("Update Transcriptionist");
        assignButton.setEnabled(true);
        deleteButton.setEnabled(true);
    }

    private void resetForm() {
        editingTransId = null;
        transTable.clearSelection();
        nameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        empCodeField.setText("");
        specialtyField.setText("");
        availabilityCombo.setSelectedItem("AVAILABLE");
        formTitleLabel.setText("Add Transcriptionist");
        saveButton.setText("Add Transcriptionist");
        assignButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }

    private static class RequestChoice {
        private final TranscriptionRequest request;

        RequestChoice(TranscriptionRequest request) {
            this.request = request;
        }

        @Override
        public String toString() {
            return "Req #" + request.getRequestId() + " | "
                    + (request.getAudioFileName() != null ? request.getAudioFileName() : "Audio #" + request.getAudioId())
                    + " (" + request.getPriority() + ")";
        }
    }
}
