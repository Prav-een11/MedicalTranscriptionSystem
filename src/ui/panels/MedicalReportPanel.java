package ui.panels;

import model.MedicalReport;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * Medical Report Management screen with search by Report ID / keyword,
 * JTable listing, live formatted Report Preview, and Create/Edit/Delete dialogs.
 */
public class MedicalReportPanel extends JPanel implements RefreshablePanel {

    private final ServiceContext context;
    private final Runnable onQueueChanged;

    private final JTextField searchField;
    private final DefaultTableModel tableModel;
    private final JTable reportTable;
    private final JTextArea previewArea;

    private final JButton editButton;
    private final JButton deleteButton;

    private List<MedicalReport> loadedReports = new ArrayList<>();
    private MedicalReport selectedReport = null;

    public MedicalReportPanel(ServiceContext context, Runnable onQueueChanged) {
        this.context = context;
        this.onQueueChanged = onQueueChanged;

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Top Toolbar Card
        JPanel toolbarCard = UITheme.createCardPanel();
        toolbarCard.setLayout(new BorderLayout(12, 0));

        JPanel searchLeft = new JPanel(new BorderLayout(10, 0));
        searchLeft.setOpaque(false);
        searchField = UITheme.createTextField();
        searchField.setPreferredSize(new Dimension(260, 34));
        searchField.setToolTipText("Search by Report ID, Patient Name, Doctor or Diagnosis");

        JPanel searchBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBtns.setOpaque(false);
        JButton searchBtn = UITheme.createPrimaryButton("Search");
        JButton resetBtn = UITheme.createSecondaryButton("Show All");
        searchBtns.add(searchBtn);
        searchBtns.add(resetBtn);

        searchLeft.add(UITheme.createFieldLabel("Search Report:"), BorderLayout.WEST);
        searchLeft.add(searchField, BorderLayout.CENTER);
        searchLeft.add(searchBtns, BorderLayout.EAST);

        JPanel crudBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        crudBtns.setOpaque(false);
        JButton createBtn = UITheme.createSuccessButton("+ Create Report");
        editButton = UITheme.createAccentButton("Edit Report");
        deleteButton = UITheme.createDangerButton("Delete Report");
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        crudBtns.add(createBtn);
        crudBtns.add(editButton);
        crudBtns.add(deleteButton);

        toolbarCard.add(searchLeft, BorderLayout.WEST);
        toolbarCard.add(crudBtns, BorderLayout.EAST);

        // Center Split: Reports Table + Clinical Preview Pane
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.add(UITheme.createSectionHeader("Completed Medical Reports"), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Patient", "Age", "Gender", "Doctor", "Transcriptionist", "Audio File", "Date", "Diagnosis"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        reportTable = new JTable(tableModel);
        UITheme.styleTable(reportTable);
        reportTable.getColumnModel().getColumn(0).setPreferredWidth(42);
        reportTable.getColumnModel().getColumn(2).setPreferredWidth(45);
        reportTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });
        tableCard.add(UITheme.wrapTable(reportTable), BorderLayout.CENTER);

        JPanel previewCard = UITheme.createCardPanel();
        previewCard.setLayout(new BorderLayout(0, 8));
        previewCard.add(UITheme.createSectionHeader("Full Medical Report Preview"), BorderLayout.NORTH);

        previewArea = new JTextArea();
        previewArea.setEditable(false);
        previewArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        previewArea.setForeground(UITheme.TEXT_PRIMARY);
        previewArea.setBackground(new Color(250, 252, 255));
        previewArea.setBorder(new EmptyBorder(12, 14, 12, 14));
        previewArea.setText("Select a medical report above to inspect its full clinical transcription.");
        JScrollPane previewScroll = new JScrollPane(previewArea);
        previewScroll.setBorder(javax.swing.BorderFactory.createLineBorder(UITheme.BORDER_LIGHT, 1));
        previewCard.add(previewScroll, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableCard, previewCard);
        splitPane.setDividerLocation(330);
        splitPane.setResizeWeight(0.55);
        splitPane.setBorder(null);
        splitPane.setOpaque(false);

        add(toolbarCard, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        // Listeners
        searchBtn.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshData();
        });
        createBtn.addActionListener(e -> openCreateDialog());
        editButton.addActionListener(e -> openEditDialog());
        deleteButton.addActionListener(e -> deleteSelectedReport());
    }

    @Override
    public void refreshData() {
        SwingWorker<List<MedicalReport>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MedicalReport> doInBackground() throws Exception {
                return context.getReportService().getAllReports();
            }

            @Override
            protected void done() {
                try {
                    populateTable(get());
                    onQueueChanged.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(MedicalReportPanel.this, "Failed to load reports: " + cause.getMessage());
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
        SwingWorker<List<MedicalReport>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<MedicalReport> doInBackground() throws Exception {
                if (query.matches("\\d+")) {
                    List<MedicalReport> single = new ArrayList<>();
                    single.add(context.getReportService().getReportById(Integer.parseInt(query)));
                    return single;
                }
                String lower = query.toLowerCase();
                List<MedicalReport> filtered = new ArrayList<>();
                for (MedicalReport mr : context.getReportService().getAllReports()) {
                    if (mr.getPatientName().toLowerCase().contains(lower)
                            || (mr.getDoctorName() != null && mr.getDoctorName().toLowerCase().contains(lower))
                            || mr.getDiagnosisSummary().toLowerCase().contains(lower)) {
                        filtered.add(mr);
                    }
                }
                return filtered;
            }

            @Override
            protected void done() {
                try {
                    List<MedicalReport> results = get();
                    populateTable(results);
                    if (results.isEmpty()) {
                        UITheme.showWarning(MedicalReportPanel.this, "No medical reports matched '" + query + "'.");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(MedicalReportPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void openCreateDialog() {
        new MedicalReportDialog(this, context, null, null, this::refreshData).setVisible(true);
    }

    private void openEditDialog() {
        if (selectedReport == null) {
            return;
        }
        new MedicalReportDialog(this, context, null, selectedReport, this::refreshData).setVisible(true);
    }

    private void deleteSelectedReport() {
        if (selectedReport == null) {
            return;
        }
        int reportId = selectedReport.getReportId();
        String patient = selectedReport.getPatientName();
        if (!UITheme.confirmAction(this,
                "Delete Medical Report #" + reportId + " for patient '" + patient + "'?",
                "Confirm Report Deletion")) {
            return;
        }

        deleteButton.setEnabled(false);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                context.getReportService().deleteReport(reportId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    UITheme.showSuccess(MedicalReportPanel.this, "Medical Report #" + reportId + " deleted.");
                    refreshData();
                } catch (Exception ex) {
                    deleteButton.setEnabled(true);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(MedicalReportPanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void populateTable(List<MedicalReport> reports) {
        this.loadedReports = reports;
        tableModel.setRowCount(0);
        for (MedicalReport mr : reports) {
            tableModel.addRow(new Object[]{
                    mr.getReportId(),
                    mr.getPatientName(),
                    mr.getPatientAge(),
                    mr.getPatientGender(),
                    mr.getDoctorName() != null ? mr.getDoctorName() : "Doc #" + mr.getDoctorId(),
                    mr.getTranscriptionistName() != null ? mr.getTranscriptionistName() : "N/A",
                    mr.getAudioFileName() != null ? mr.getAudioFileName() : "Audio #" + mr.getAudioId(),
                    mr.getReportDate(),
                    mr.getDiagnosisSummary()
            });
        }
        selectedReport = null;
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        previewArea.setText("Select a medical report above to inspect its full clinical transcription.");
    }

    private void onRowSelected() {
        int row = reportTable.getSelectedRow();
        if (row < 0 || row >= loadedReports.size()) {
            selectedReport = null;
            editButton.setEnabled(false);
            deleteButton.setEnabled(false);
            return;
        }
        selectedReport = loadedReports.get(row);
        editButton.setEnabled(true);
        deleteButton.setEnabled(true);
        previewArea.setText(selectedReport.displayFullReport());
        previewArea.setCaretPosition(0);
    }
}
