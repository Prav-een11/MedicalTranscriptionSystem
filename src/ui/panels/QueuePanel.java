package ui.panels;

import exception.EmptyQueueException;
import model.AudioFile;
import model.TranscriptionRequest;
import model.Transcriptionist;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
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
import java.util.List;

/**
 * Queue Management screen demonstrating genuine FIFO (First-In-First-Out) operations
 * (Enqueue, Dequeue, Peek, Empty Check, Traversal) synchronized with MySQL.
 */
public class QueuePanel extends JPanel implements RefreshablePanel {

    private final ServiceContext context;
    private final Runnable onQueueChanged;

    private final JLabel queueStatusBadge;
    private final JLabel peekBannerLabel;

    private final DefaultTableModel fifoTableModel;
    private final DefaultTableModel historyTableModel;
    private final JComboBox<String> historyFilterCombo;

    // Enqueue Form
    private final JComboBox<AudioChoice> audioCombo;
    private final JComboBox<String> priorityCombo;
    private final JTextField notesField;
    private final JButton enqueueButton;

    // Dequeue Form
    private final JComboBox<TransChoice> transCombo;
    private final JCheckBox createReportCheck;
    private final JButton dequeueButton;

    public QueuePanel(ServiceContext context, Runnable onQueueChanged) {
        this.context = context;
        this.onQueueChanged = onQueueChanged;

        setLayout(new BorderLayout(16, 14));
        setBackground(UITheme.CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // Top FIFO Status & Peek Operations Bar
        JPanel topCard = UITheme.createCardPanel();
        topCard.setLayout(new BorderLayout(16, 0));

        JPanel statusInfo = new JPanel();
        statusInfo.setOpaque(false);
        statusInfo.setLayout(new BoxLayout(statusInfo, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);
        titleRow.add(UITheme.createSectionHeader("FIFO Queue Head (LinkedList Queue)"));
        queueStatusBadge = new JLabel("EMPTY");
        queueStatusBadge.setFont(UITheme.FONT_SMALL);
        queueStatusBadge.setOpaque(true);
        queueStatusBadge.setBorder(new EmptyBorder(3, 10, 3, 10));
        titleRow.add(queueStatusBadge);

        peekBannerLabel = new JLabel("Queue is empty.");
        peekBannerLabel.setFont(UITheme.FONT_BODY);
        peekBannerLabel.setForeground(UITheme.TEXT_MUTED);
        peekBannerLabel.setBorder(new EmptyBorder(4, 5, 0, 0));

        statusInfo.add(titleRow);
        statusInfo.add(peekBannerLabel);

        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        topButtons.setOpaque(false);
        JButton peekBtn = UITheme.createAccentButton("Peek Next (FIFO)");
        JButton emptyBtn = UITheme.createSecondaryButton("Check Empty");
        JButton syncBtn = UITheme.createSecondaryButton("Sync from MySQL");

        peekBtn.addActionListener(e -> handlePeek());
        emptyBtn.addActionListener(e -> handleCheckEmpty());
        syncBtn.addActionListener(e -> refreshData());

        topButtons.add(peekBtn);
        topButtons.add(emptyBtn);
        topButtons.add(syncBtn);

        topCard.add(statusInfo, BorderLayout.CENTER);
        topCard.add(topButtons, BorderLayout.EAST);

        // Center Tabbed Tables (Pending FIFO vs All/Completed History)
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_BODY_BOLD);

        fifoTableModel = new DefaultTableModel(
                new String[]{"FIFO Pos", "Req ID", "Audio File", "Doctor", "Priority", "Status", "Requested At", "Notes"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable fifoTable = new JTable(fifoTableModel);
        UITheme.styleTable(fifoTable);
        fifoTable.getColumnModel().getColumn(0).setPreferredWidth(68);
        fifoTable.getColumnModel().getColumn(1).setPreferredWidth(58);
        fifoTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createStatusBadgeRenderer());
        fifoTable.getColumnModel().getColumn(5).setCellRenderer(UITheme.createStatusBadgeRenderer());

        JPanel pendingTab = UITheme.createCardPanel();
        pendingTab.setLayout(new BorderLayout(0, 8));
        pendingTab.add(UITheme.wrapTable(fifoTable), BorderLayout.CENTER);

        // Tab 2: Request History (Pending, In-Progress, Completed)
        JPanel historyTab = UITheme.createCardPanel();
        historyTab.setLayout(new BorderLayout(0, 10));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        filterBar.add(UITheme.createFieldLabel("Filter by Status:"));
        historyFilterCombo = UITheme.createComboBox(new String[]{"ALL", "PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED"});
        historyFilterCombo.addActionListener(e -> loadHistoryFiltered());
        filterBar.add(historyFilterCombo);

        historyTableModel = new DefaultTableModel(
                new String[]{"Req ID", "Audio File", "Doctor", "Transcriptionist", "Priority", "Status", "Requested At", "Completed At"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable historyTable = new JTable(historyTableModel);
        UITheme.styleTable(historyTable);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        historyTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createStatusBadgeRenderer());
        historyTable.getColumnModel().getColumn(5).setCellRenderer(UITheme.createStatusBadgeRenderer());

        historyTab.add(filterBar, BorderLayout.NORTH);
        historyTab.add(UITheme.wrapTable(historyTable), BorderLayout.CENTER);

        tabs.addTab("Pending Queue (FIFO Order)", pendingTab);
        tabs.addTab("All & Completed Requests (MySQL)", historyTab);

        // Right Controls Card (Enqueue & Dequeue Forms)
        JPanel rightCard = UITheme.createCardPanel();
        rightCard.setPreferredSize(new Dimension(345, 0));
        rightCard.setLayout(new GridLayout(2, 1, 0, 16));

        // Enqueue Section
        JPanel enqueueBox = new JPanel();
        enqueueBox.setOpaque(false);
        enqueueBox.setLayout(new BoxLayout(enqueueBox, BoxLayout.Y_AXIS));

        audioCombo = new JComboBox<>();
        UITheme.styleInputField(audioCombo);
        audioCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        audioCombo.setAlignmentX(LEFT_ALIGNMENT);

        priorityCombo = UITheme.createComboBox(new String[]{"NORMAL", "HIGH", "URGENT"});
        priorityCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        priorityCombo.setAlignmentX(LEFT_ALIGNMENT);

        notesField = UITheme.createTextField();
        notesField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        notesField.setAlignmentX(LEFT_ALIGNMENT);

        enqueueButton = UITheme.createPrimaryButton("Enqueue Request (Add to Rear)");
        enqueueButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        enqueueButton.setAlignmentX(LEFT_ALIGNMENT);
        enqueueButton.addActionListener(e -> handleEnqueue());

        enqueueBox.add(UITheme.createSectionHeader("1. Enqueue Request"));
        enqueueBox.add(Box.createVerticalStrut(8));
        enqueueBox.add(alignedLabel("Select Audio File *"));
        enqueueBox.add(Box.createVerticalStrut(4));
        enqueueBox.add(audioCombo);
        enqueueBox.add(Box.createVerticalStrut(8));
        enqueueBox.add(alignedLabel("Priority"));
        enqueueBox.add(Box.createVerticalStrut(4));
        enqueueBox.add(priorityCombo);
        enqueueBox.add(Box.createVerticalStrut(8));
        enqueueBox.add(alignedLabel("Request Notes"));
        enqueueBox.add(Box.createVerticalStrut(4));
        enqueueBox.add(notesField);
        enqueueBox.add(Box.createVerticalStrut(10));
        enqueueBox.add(enqueueButton);

        // Dequeue Section
        JPanel dequeueBox = new JPanel();
        dequeueBox.setOpaque(false);
        dequeueBox.setLayout(new BoxLayout(dequeueBox, BoxLayout.Y_AXIS));
        dequeueBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_LIGHT),
                new EmptyBorder(12, 0, 0, 0)
        ));

        transCombo = new JComboBox<>();
        UITheme.styleInputField(transCombo);
        transCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        transCombo.setAlignmentX(LEFT_ALIGNMENT);

        createReportCheck = new JCheckBox("Complete & Create Medical Report now");
        createReportCheck.setOpaque(false);
        createReportCheck.setFont(UITheme.FONT_BODY);
        createReportCheck.setForeground(UITheme.TEXT_PRIMARY);
        createReportCheck.setAlignmentX(LEFT_ALIGNMENT);

        dequeueButton = UITheme.createSuccessButton("Dequeue & Process Oldest (FIFO)");
        dequeueButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        dequeueButton.setAlignmentX(LEFT_ALIGNMENT);
        dequeueButton.addActionListener(e -> handleDequeue());

        dequeueBox.add(UITheme.createSectionHeader("2. Dequeue Oldest (FIFO)"));
        dequeueBox.add(Box.createVerticalStrut(8));
        dequeueBox.add(alignedLabel("Assign Available Transcriptionist *"));
        dequeueBox.add(Box.createVerticalStrut(4));
        dequeueBox.add(transCombo);
        dequeueBox.add(Box.createVerticalStrut(10));
        dequeueBox.add(createReportCheck);
        dequeueBox.add(Box.createVerticalStrut(12));
        dequeueBox.add(dequeueButton);
        dequeueBox.add(Box.createVerticalGlue());

        rightCard.add(enqueueBox);
        rightCard.add(dequeueBox);

        add(topCard, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(rightCard, BorderLayout.EAST);
    }

    private JLabel alignedLabel(String text) {
        JLabel lbl = UITheme.createFieldLabel(text);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        return lbl;
    }

    @Override
    public void refreshData() {
        String selectedFilter = (String) historyFilterCombo.getSelectedItem();
        SwingWorker<QueueLoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected QueueLoadResult doInBackground() throws Exception {
                context.getQueueService().syncQueueFromDatabase();
                List<TranscriptionRequest> pending = context.getQueueService().getPendingQueueSnapshot();
                List<TranscriptionRequest> history = "ALL".equals(selectedFilter)
                        ? context.getQueueService().getAllRequests()
                        : context.getQueueService().getRequestsByStatus(selectedFilter);
                List<AudioFile> audios = context.getAudioFileService().getAllAudioFiles();
                List<Transcriptionist> available = context.getTranscriptionistService().getAvailableTranscriptionists();
                return new QueueLoadResult(pending, history, audios, available);
            }

            @Override
            protected void done() {
                try {
                    QueueLoadResult res = get();
                    updateQueueUI(res);
                    onQueueChanged.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(QueuePanel.this, "Failed to sync queue: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void loadHistoryFiltered() {
        String selectedFilter = (String) historyFilterCombo.getSelectedItem();
        SwingWorker<List<TranscriptionRequest>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<TranscriptionRequest> doInBackground() throws Exception {
                return "ALL".equals(selectedFilter)
                        ? context.getQueueService().getAllRequests()
                        : context.getQueueService().getRequestsByStatus(selectedFilter);
            }

            @Override
            protected void done() {
                try {
                    populateHistoryTable(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(QueuePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void updateQueueUI(QueueLoadResult res) {
        fifoTableModel.setRowCount(0);
        int pos = 1;
        for (TranscriptionRequest r : res.pending) {
            fifoTableModel.addRow(new Object[]{
                    pos == 1 ? "#1 (NEXT)" : "#" + pos,
                    r.getRequestId(),
                    r.getAudioFileName() != null ? r.getAudioFileName() : "Audio #" + r.getAudioId(),
                    r.getDoctorName() != null ? r.getDoctorName() : "Doc #" + r.getDoctorId(),
                    r.getPriority(),
                    r.getStatus(),
                    r.getRequestedAt(),
                    r.getRequestNotes() == null ? "" : r.getRequestNotes()
            });
            pos++;
        }

        if (res.pending.isEmpty()) {
            queueStatusBadge.setText("EMPTY (0)");
            queueStatusBadge.setBackground(new Color(241, 245, 249));
            queueStatusBadge.setForeground(UITheme.TEXT_MUTED);
            peekBannerLabel.setText("No pending requests in Queue. Enqueue an audio file to begin FIFO processing.");
            peekBannerLabel.setForeground(UITheme.TEXT_MUTED);
        } else {
            queueStatusBadge.setText("PENDING: " + res.pending.size());
            queueStatusBadge.setBackground(UITheme.INFO_BG);
            queueStatusBadge.setForeground(UITheme.INFO_FG);
            TranscriptionRequest head = res.pending.get(0);
            peekBannerLabel.setText(String.format(
                    "Oldest Request -> Req #%d | Audio: %s | Doctor: %s | Priority: %s",
                    head.getRequestId(),
                    head.getAudioFileName() != null ? head.getAudioFileName() : "Audio #" + head.getAudioId(),
                    head.getDoctorName() != null ? head.getDoctorName() : "Doc #" + head.getDoctorId(),
                    head.getPriority()));
            peekBannerLabel.setForeground(UITheme.TEXT_PRIMARY);
        }

        populateHistoryTable(res.history);

        audioCombo.removeAllItems();
        for (AudioFile af : res.audios) {
            if ("SUBMITTED".equalsIgnoreCase(af.getStatus())) {
                audioCombo.addItem(new AudioChoice(af));
            }
        }

        transCombo.removeAllItems();
        for (Transcriptionist t : res.available) {
            transCombo.addItem(new TransChoice(t));
        }
    }

    private void populateHistoryTable(List<TranscriptionRequest> list) {
        historyTableModel.setRowCount(0);
        for (TranscriptionRequest r : list) {
            historyTableModel.addRow(new Object[]{
                    r.getRequestId(),
                    r.getAudioFileName() != null ? r.getAudioFileName() : "Audio #" + r.getAudioId(),
                    r.getDoctorName() != null ? r.getDoctorName() : "Doc #" + r.getDoctorId(),
                    r.getTranscriptionistName() != null ? r.getTranscriptionistName() : "Unassigned",
                    r.getPriority(),
                    r.getStatus(),
                    r.getRequestedAt(),
                    r.getCompletedAt() == null ? "-" : r.getCompletedAt()
            });
        }
    }

    private void handleEnqueue() {
        AudioChoice chosen = (AudioChoice) audioCombo.getSelectedItem();
        if (chosen == null) {
            UITheme.showWarning(this, "No eligible audio files available to enqueue. Register an audio file first.");
            return;
        }
        String priority = (String) priorityCombo.getSelectedItem();
        String notes = notesField.getText();
        enqueueButton.setEnabled(false);

        SwingWorker<TranscriptionRequest, Void> worker = new SwingWorker<>() {
            @Override
            protected TranscriptionRequest doInBackground() throws Exception {
                return context.getQueueService().enqueueRequest(chosen.audio.getAudioId(), priority, notes);
            }

            @Override
            protected void done() {
                enqueueButton.setEnabled(true);
                try {
                    TranscriptionRequest req = get();
                    notesField.setText("");
                    UITheme.showSuccess(QueuePanel.this,
                            "Enqueued Request #" + req.getRequestId() + " for '" + chosen.audio.getFileName() + "' (FIFO Rear).");
                    refreshData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(QueuePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void handlePeek() {
        try {
            TranscriptionRequest head = context.getQueueService().peekNextRequest();
            UITheme.showSuccess(this,
                    "Next Pending Request (FIFO Head / Peek):\n\n"
                            + "Request ID : " + head.getRequestId() + "\n"
                            + "Audio File : " + head.getAudioFileName() + "\n"
                            + "Doctor     : " + head.getDoctorName() + "\n"
                            + "Priority   : " + head.getPriority() + "\n"
                            + "Notes      : " + (head.getRequestNotes() == null ? "-" : head.getRequestNotes()));
        } catch (EmptyQueueException ex) {
            UITheme.showWarning(this, ex.getMessage());
        }
    }

    private void handleCheckEmpty() {
        if (context.getQueueService().isQueueEmpty()) {
            UITheme.showWarning(this, "Queue Status: EMPTY (0 pending requests).");
        } else {
            UITheme.showSuccess(this,
                    "Queue Status: NOT EMPTY (" + context.getQueueService().getQueueSize() + " pending request(s)).");
        }
    }

    private void handleDequeue() {
        if (context.getQueueService().isQueueEmpty()) {
            UITheme.showWarning(this, "Cannot dequeue: the Transcription Queue is currently EMPTY.");
            return;
        }
        TransChoice chosenTrans = (TransChoice) transCombo.getSelectedItem();
        if (chosenTrans == null) {
            UITheme.showWarning(this, "No AVAILABLE transcriptionists found. Mark a transcriptionist AVAILABLE first.");
            return;
        }
        boolean openReportAfter = createReportCheck.isSelected();
        dequeueButton.setEnabled(false);

        SwingWorker<TranscriptionRequest, Void> worker = new SwingWorker<>() {
            @Override
            protected TranscriptionRequest doInBackground() throws Exception {
                return context.getQueueService().dequeueAndProcessNext(
                        chosenTrans.t.getTranscriptionistId(), false);
            }

            @Override
            protected void done() {
                dequeueButton.setEnabled(true);
                try {
                    TranscriptionRequest processed = get();
                    refreshData();
                    if (openReportAfter) {
                        new MedicalReportDialog(
                                QueuePanel.this, context, processed.getRequestId(), null,
                                QueuePanel.this::refreshData).setVisible(true);
                    } else {
                        UITheme.showSuccess(QueuePanel.this,
                                "Dequeued Request #" + processed.getRequestId()
                                        + " (FIFO Head) and assigned to " + processed.getTranscriptionistName()
                                        + ".\nStatus updated to IN_PROGRESS in MySQL.");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    UITheme.showError(QueuePanel.this, cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private record QueueLoadResult(
            List<TranscriptionRequest> pending,
            List<TranscriptionRequest> history,
            List<AudioFile> audios,
            List<Transcriptionist> available
    ) {
    }

    private static class AudioChoice {
        private final AudioFile audio;

        AudioChoice(AudioFile audio) {
            this.audio = audio;
        }

        @Override
        public String toString() {
            return "Audio #" + audio.getAudioId() + " - " + audio.getFileName();
        }
    }

    private static class TransChoice {
        private final Transcriptionist t;

        TransChoice(Transcriptionist t) {
            this.t = t;
        }

        @Override
        public String toString() {
            return t.getTranscriptionistId() + " - " + t.getName() + " (" + t.getSpecialtyArea() + ")";
        }
    }
}
