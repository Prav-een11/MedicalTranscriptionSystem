package ui;

import ui.panels.AudioFilePanel;
import ui.panels.DashboardPanel;
import ui.panels.DoctorPanel;
import ui.panels.MedicalReportPanel;
import ui.panels.QueuePanel;
import ui.panels.RefreshablePanel;
import ui.panels.TranscriptionistPanel;
import ui.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main Hospital Management Desktop Frame with Left Sidebar Navigation,
 * Top Status Header, and CardLayout module panels.
 */
public class MainFrame extends JFrame {

    private final ServiceContext context;
    private final String loggedInUser;

    private final CardLayout cardLayout;
    private final JPanel contentArea;
    private final JLabel pageTitleLabel;
    private final JLabel pageSubtitleLabel;
    private final JLabel queuePillLabel;

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, RefreshablePanel> panels = new LinkedHashMap<>();
    private final Map<String, String[]> pageMeta = new LinkedHashMap<>();
    private String activeKey = "DASHBOARD";

    public MainFrame(ServiceContext context, String loggedInUser) {
        this.context = context;
        this.loggedInUser = loggedInUser;

        setTitle("Medical Transcription Service System - Hospital Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.CANVAS_BG);

        // Initialize page titles/subtitles
        pageMeta.put("DASHBOARD", new String[]{"Hospital Dashboard", "Real-time overview of doctors, dictations, FIFO queue & reports"});
        pageMeta.put("DOCTORS", new String[]{"Doctor Management", "Register, search, update and delete physician records"});
        pageMeta.put("AUDIO", new String[]{"Audio File Management", "Register dictation metadata, search files and update status"});
        pageMeta.put("TRANSCRIPTIONISTS", new String[]{"Transcriptionist Management", "Manage transcriptionists, availability and request assignments"});
        pageMeta.put("QUEUE", new String[]{"Transcription Queue (FIFO)", "Manage LinkedList FIFO queue operations synchronized with MySQL"});
        pageMeta.put("REPORTS", new String[]{"Medical Report Management", "Create, search, review, update and delete clinical reports"});

        // Sidebar
        root.add(buildSidebar(), BorderLayout.WEST);

        // Main Right Area (Top Header + CardLayout Content)
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(UITheme.CANVAS_BG);

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);
        topHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        pageTitleLabel = new JLabel("Hospital Dashboard");
        pageTitleLabel.setFont(UITheme.FONT_TITLE);
        pageTitleLabel.setForeground(UITheme.TEXT_PRIMARY);
        pageSubtitleLabel = new JLabel(pageMeta.get("DASHBOARD")[1]);
        pageSubtitleLabel.setFont(UITheme.FONT_SUBTITLE);
        pageSubtitleLabel.setForeground(UITheme.TEXT_MUTED);
        titleBox.add(pageTitleLabel);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(pageSubtitleLabel);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        headerRight.setOpaque(false);

        queuePillLabel = new JLabel("FIFO Queue: 0 Pending");
        queuePillLabel.setFont(UITheme.FONT_BODY_BOLD);
        queuePillLabel.setForeground(UITheme.INFO_FG);
        queuePillLabel.setBackground(UITheme.INFO_BG);
        queuePillLabel.setOpaque(true);
        queuePillLabel.setBorder(new EmptyBorder(7, 12, 7, 12));

        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshActivePanel());

        headerRight.add(queuePillLabel);
        headerRight.add(refreshBtn);

        topHeader.add(titleBox, BorderLayout.WEST);
        topHeader.add(headerRight, BorderLayout.EAST);

        cardLayout = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(UITheme.CANVAS_BG);

        // Register all 6 screens
        DashboardPanel dashboardPanel = new DashboardPanel(context, this::navigateTo);
        DoctorPanel doctorPanel = new DoctorPanel(context, this::handleExternalQueueChange);
        AudioFilePanel audioPanel = new AudioFilePanel(context, this::handleExternalQueueChange);
        TranscriptionistPanel transcriptionistPanel = new TranscriptionistPanel(context, this::handleExternalQueueChange);
        QueuePanel queuePanel = new QueuePanel(context, this::updateQueueBadge);
        MedicalReportPanel reportPanel = new MedicalReportPanel(context, this::handleExternalQueueChange);

        registerPanel("DASHBOARD", dashboardPanel);
        registerPanel("DOCTORS", doctorPanel);
        registerPanel("AUDIO", audioPanel);
        registerPanel("TRANSCRIPTIONISTS", transcriptionistPanel);
        registerPanel("QUEUE", queuePanel);
        registerPanel("REPORTS", reportPanel);

        rightContainer.add(topHeader, BorderLayout.NORTH);
        rightContainer.add(contentArea, BorderLayout.CENTER);
        root.add(rightContainer, BorderLayout.CENTER);

        setContentPane(root);
        navigateTo("DASHBOARD");
    }

    private void registerPanel(String key, RefreshablePanel panel) {
        panels.put(key, panel);
        contentArea.add((JPanel) panel, key);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 820));
        sidebar.setBackground(UITheme.SIDEBAR_BG);

        // Top Brand Logo
        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(30, 64, 100)),
                new EmptyBorder(22, 20, 20, 20)
        ));

        JLabel title = new JLabel("MEDTRANS PRO");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Medical Transcription System");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(new Color(147, 197, 253));

        brandBox.add(title);
        brandBox.add(Box.createVerticalStrut(4));
        brandBox.add(sub);

        // Navigation Links
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(16, 12, 16, 12));

        addNavButton(navList, "DASHBOARD", "Dashboard");
        addNavButton(navList, "DOCTORS", "Doctor Management");
        addNavButton(navList, "AUDIO", "Audio Files");
        addNavButton(navList, "TRANSCRIPTIONISTS", "Transcriptionists");
        addNavButton(navList, "QUEUE", "Queue Management (FIFO)");
        addNavButton(navList, "REPORTS", "Medical Reports");

        // Bottom User & Logout Footer
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(30, 64, 100)),
                new EmptyBorder(16, 18, 20, 18)
        ));

        JLabel userLabel = new JLabel("Operator: " + loggedInUser);
        userLabel.setFont(UITheme.FONT_BODY_BOLD);
        userLabel.setForeground(Color.WHITE);

        JLabel dbBadge = new JLabel("● MySQL Connected");
        dbBadge.setFont(UITheme.FONT_SMALL);
        dbBadge.setForeground(new Color(134, 239, 172));

        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.setFont(UITheme.FONT_BUTTON);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setBackground(new Color(30, 58, 95));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(new EmptyBorder(9, 14, 9, 14));
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        logoutBtn.setAlignmentX(LEFT_ALIGNMENT);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            if (UITheme.confirmAction(this, "Sign out and return to the Login screen?", "Confirm Sign Out")) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });

        footer.add(userLabel);
        footer.add(Box.createVerticalStrut(4));
        footer.add(dbBadge);
        footer.add(Box.createVerticalStrut(14));
        footer.add(logoutBtn);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel container, String key, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(new Color(219, 234, 254));
        btn.setBackground(UITheme.SIDEBAR_BG);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(12, 16, 12, 16));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!key.equals(activeKey)) {
                    btn.setBackground(UITheme.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!key.equals(activeKey)) {
                    btn.setBackground(UITheme.SIDEBAR_BG);
                }
            }
        });

        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    public void navigateTo(String key) {
        this.activeKey = key;
        cardLayout.show(contentArea, key);

        String[] meta = pageMeta.getOrDefault(key, new String[]{key, ""});
        pageTitleLabel.setText(meta[0]);
        pageSubtitleLabel.setText(meta[1]);

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(key);
            JButton b = entry.getValue();
            b.setBackground(isActive ? UITheme.SIDEBAR_ACTIVE : UITheme.SIDEBAR_BG);
            b.setForeground(isActive ? Color.WHITE : new Color(203, 213, 225));
            b.setBorder(isActive
                    ? BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 4, 0, 0, new Color(56, 189, 248)),
                            new EmptyBorder(12, 12, 12, 16))
                    : new EmptyBorder(12, 16, 12, 16));
        }

        refreshActivePanel();
    }

    private void refreshActivePanel() {
        RefreshablePanel panel = panels.get(activeKey);
        if (panel != null) {
            panel.refreshData();
        }
        updateQueueBadge();
    }

    private void handleExternalQueueChange() {
        updateQueueBadge();
        if (!"QUEUE".equals(activeKey) && panels.get("QUEUE") != null) {
            panels.get("QUEUE").refreshData();
        }
        if (!"DASHBOARD".equals(activeKey) && panels.get("DASHBOARD") != null) {
            panels.get("DASHBOARD").refreshData();
        }
    }

    public void updateQueueBadge() {
        int size = context.getQueueService().getQueueSize();
        if (size == 0) {
            queuePillLabel.setText("FIFO Queue: Empty (0)");
            queuePillLabel.setBackground(new Color(241, 245, 249));
            queuePillLabel.setForeground(UITheme.TEXT_MUTED);
        } else {
            queuePillLabel.setText("FIFO Queue: " + size + " Pending");
            queuePillLabel.setBackground(UITheme.INFO_BG);
            queuePillLabel.setForeground(UITheme.INFO_FG);
        }
    }
}
