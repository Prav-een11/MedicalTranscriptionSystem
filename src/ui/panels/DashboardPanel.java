package ui.panels;

import model.DashboardStats;
import model.MedicalReport;
import model.TranscriptionRequest;
import ui.ServiceContext;
import ui.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;

/**
 * Modern Hospital Dashboard with 6 real-time MySQL summary cards,
 * live FIFO Queue Peek banner, and recent activity tables.
 */
public class DashboardPanel extends JPanel implements RefreshablePanel {

    private final ServiceContext context;
    private final Consumer<String> navigator;

    private JLabel doctorsValueLabel;
    private JLabel transcriptionistsValueLabel;
    private JLabel audioValueLabel;
    private JLabel pendingValueLabel;
    private JLabel completedValueLabel;
    private JLabel reportsValueLabel;

    private JLabel peekSummaryLabel;
    private DefaultTableModel pendingQueueModel;
    private DefaultTableModel recentReportsModel;

    public DashboardPanel(ServiceContext context, Consumer<String> navigator) {
        this.context = context;
        this.navigator = navigator;

        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.CANVAS_BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        add(buildTopCardsAndPeekSection(), BorderLayout.NORTH);
        add(buildBottomTablesSection(), BorderLayout.CENTER);
    }

    private JPanel buildTopCardsAndPeekSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 14));
        wrapper.setOpaque(false);

        JPanel cardsGrid = new JPanel(new GridLayout(2, 3, 14, 14));
        cardsGrid.setOpaque(false);

        doctorsValueLabel = new JLabel("0");
        transcriptionistsValueLabel = new JLabel("0");
        audioValueLabel = new JLabel("0");
        pendingValueLabel = new JLabel("0");
        completedValueLabel = new JLabel("0");
        reportsValueLabel = new JLabel("0");

        cardsGrid.add(createSummaryCard("Total Doctors", doctorsValueLabel,
                "Registered physicians", UITheme.PRIMARY_BLUE));
        cardsGrid.add(createSummaryCard("Transcriptionists", transcriptionistsValueLabel,
                "Medical transcription staff", UITheme.ACCENT_TEAL));
        cardsGrid.add(createSummaryCard("Audio Files", audioValueLabel,
                "Submitted dictations", new Color(79, 70, 229)));
        cardsGrid.add(createSummaryCard("Pending Queue (FIFO)", pendingValueLabel,
                "Waiting in LinkedList queue", UITheme.WARNING_FG));
        cardsGrid.add(createSummaryCard("Completed Transcriptions", completedValueLabel,
                "Processed requests", UITheme.SUCCESS_FG));
        cardsGrid.add(createSummaryCard("Medical Reports", reportsValueLabel,
                "Finalized patient reports", new Color(13, 148, 136)));

        // Live FIFO Peek & Quick Actions Bar
        JPanel peekCard = UITheme.createCardPanel();
        peekCard.setLayout(new BorderLayout(16, 0));

        JPanel peekInfo = new JPanel();
        peekInfo.setOpaque(false);
        peekInfo.setLayout(new BoxLayout(peekInfo, BoxLayout.Y_AXIS));

        JLabel peekTitle = UITheme.createSectionHeader("Next in FIFO Transcription Queue (Live Peek)");
        peekSummaryLabel = new JLabel("Checking FIFO queue...");
        peekSummaryLabel.setFont(UITheme.FONT_BODY);
        peekSummaryLabel.setForeground(UITheme.TEXT_MUTED);
        peekInfo.add(peekTitle);
        peekInfo.add(Box.createVerticalStrut(4));
        peekInfo.add(peekSummaryLabel);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickActions.setOpaque(false);
        JButton btnAudio = UITheme.createSecondaryButton("Register Audio");
        btnAudio.addActionListener(e -> navigator.accept("AUDIO"));
        JButton btnQueue = UITheme.createPrimaryButton("Process Queue (FIFO)");
        btnQueue.addActionListener(e -> navigator.accept("QUEUE"));
        JButton btnReport = UITheme.createAccentButton("Medical Reports");
        btnReport.addActionListener(e -> navigator.accept("REPORTS"));

        quickActions.add(btnAudio);
        quickActions.add(btnQueue);
        quickActions.add(btnReport);

        peekCard.add(peekInfo, BorderLayout.CENTER);
        peekCard.add(quickActions, BorderLayout.EAST);

        wrapper.add(cardsGrid, BorderLayout.CENTER);
        wrapper.add(peekCard, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel createSummaryCard(String title, JLabel valueLabel, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(12, 4));
        card.setBackground(UITheme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_LIGHT, 1),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 5, 0, 0, accentColor),
                        new EmptyBorder(14, 16, 14, 16)
                )
        ));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UITheme.FONT_BODY_BOLD);
        titleLabel.setForeground(UITheme.TEXT_MUTED);

        valueLabel.setFont(UITheme.FONT_CARD_VALUE);
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);

        JLabel subLabel = new JLabel(subtitle);
        subLabel.setFont(UITheme.FONT_SMALL);
        subLabel.setForeground(UITheme.TEXT_MUTED);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(titleLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(valueLabel);
        body.add(Box.createVerticalStrut(2));
        body.add(subLabel);

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBottomTablesSection() {
        JPanel split = new JPanel(new GridLayout(1, 2, 16, 0));
        split.setOpaque(false);

        // Left: Pending FIFO Queue Snapshot
        JPanel queueCard = UITheme.createCardPanel();
        queueCard.setLayout(new BorderLayout(0, 10));
        queueCard.add(UITheme.createSectionHeader("Pending Queue (FIFO Order)"), BorderLayout.NORTH);

        pendingQueueModel = new DefaultTableModel(
                new String[]{"Pos", "Req ID", "Audio File", "Doctor", "Priority"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable queueTable = new JTable(pendingQueueModel);
        UITheme.styleTable(queueTable);
        queueTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createStatusBadgeRenderer());
        queueTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        queueTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        queueCard.add(UITheme.wrapTable(queueTable), BorderLayout.CENTER);

        // Right: Recent Medical Reports
        JPanel reportsCard = UITheme.createCardPanel();
        reportsCard.setLayout(new BorderLayout(0, 10));
        reportsCard.add(UITheme.createSectionHeader("Recent Medical Reports"), BorderLayout.NORTH);

        recentReportsModel = new DefaultTableModel(
                new String[]{"ID", "Patient", "Doctor", "Date", "Diagnosis"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable reportsTable = new JTable(recentReportsModel);
        UITheme.styleTable(reportsTable);
        reportsTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        reportsCard.add(UITheme.wrapTable(reportsTable), BorderLayout.CENTER);

        split.setPreferredSize(new Dimension(800, 280));
        split.add(queueCard);
        split.add(reportsCard);
        return split;
    }

    @Override
    public void refreshData() {
        SwingWorker<DashboardSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardSnapshot doInBackground() throws Exception {
                context.getQueueService().syncQueueFromDatabase();
                DashboardStats stats = context.getDashboardService().getDashboardStats();
                List<TranscriptionRequest> pending = context.getQueueService().getPendingQueueSnapshot();
                List<MedicalReport> reports = context.getReportService().getAllReports();
                return new DashboardSnapshot(stats, pending, reports);
            }

            @Override
            protected void done() {
                try {
                    DashboardSnapshot data = get();
                    DashboardStats s = data.stats;
                    doctorsValueLabel.setText(String.valueOf(s.getTotalDoctors()));
                    transcriptionistsValueLabel.setText(String.valueOf(s.getTotalTranscriptionists()));
                    audioValueLabel.setText(String.valueOf(s.getTotalAudioFiles()));
                    pendingValueLabel.setText(String.valueOf(s.getPendingRequests()));
                    completedValueLabel.setText(String.valueOf(s.getCompletedTranscriptions()));
                    reportsValueLabel.setText(String.valueOf(s.getTotalMedicalReports()));

                    pendingQueueModel.setRowCount(0);
                    int pos = 1;
                    for (TranscriptionRequest r : data.pending) {
                        pendingQueueModel.addRow(new Object[]{
                                "#" + pos++,
                                r.getRequestId(),
                                r.getAudioFileName() != null ? r.getAudioFileName() : "Audio #" + r.getAudioId(),
                                r.getDoctorName() != null ? r.getDoctorName() : "Doc #" + r.getDoctorId(),
                                r.getPriority()
                        });
                    }

                    if (data.pending.isEmpty()) {
                        peekSummaryLabel.setText("Queue is currently EMPTY. No pending transcription requests.");
                        peekSummaryLabel.setForeground(UITheme.TEXT_MUTED);
                    } else {
                        TranscriptionRequest head = data.pending.get(0);
                        peekSummaryLabel.setText(String.format(
                                "Request #%d | Audio: %s | Doctor: %s | Priority: %s",
                                head.getRequestId(),
                                head.getAudioFileName() != null ? head.getAudioFileName() : "ID " + head.getAudioId(),
                                head.getDoctorName() != null ? head.getDoctorName() : "ID " + head.getDoctorId(),
                                head.getPriority()));
                        peekSummaryLabel.setForeground(UITheme.TEXT_PRIMARY);
                    }

                    recentReportsModel.setRowCount(0);
                    int start = Math.max(0, data.reports.size() - 8);
                    for (int i = data.reports.size() - 1; i >= start; i--) {
                        MedicalReport mr = data.reports.get(i);
                        recentReportsModel.addRow(new Object[]{
                                mr.getReportId(),
                                mr.getPatientName(),
                                mr.getDoctorName() != null ? mr.getDoctorName() : "Doc #" + mr.getDoctorId(),
                                mr.getReportDate(),
                                mr.getDiagnosisSummary()
                        });
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    peekSummaryLabel.setText("Failed to refresh dashboard: " + cause.getMessage());
                    peekSummaryLabel.setForeground(UITheme.DANGER_FG);
                }
            }
        };
        worker.execute();
    }

    private record DashboardSnapshot(
            DashboardStats stats,
            List<TranscriptionRequest> pending,
            List<MedicalReport> reports
    ) {
    }
}
