package ui;

import database.DatabaseConnection;
import ui.theme.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * Professional Hospital Management Login Window.
 * Verifies user credentials and establishes the MySQL JDBC + FIFO Queue connection asynchronously.
 */
public class LoginFrame extends JFrame {

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JLabel statusLabel;

    public LoginFrame() {
        setTitle("Medical Transcription Service System - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 500);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Left Hospital Branding Panel
        JPanel brandPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(
                        0, 0, UITheme.SIDEBAR_BG,
                        getWidth(), getHeight(), new Color(21, 94, 175));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        brandPanel.setPreferredSize(new Dimension(360, 500));
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(new EmptyBorder(48, 34, 34, 34));

        JLabel badge = new JLabel("MEDTRANS CLINICAL SUITE");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(new Color(147, 197, 253));

        JLabel appTitle = new JLabel("<html>Medical Transcription<br>Service System</html>");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 26));
        appTitle.setForeground(Color.WHITE);

        JLabel appDesc = new JLabel("<html>Manage doctors, dictation audio files, transcriptionists, FIFO transcription queue, and clinical reports backed by MySQL & JDBC.</html>");
        appDesc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        appDesc.setForeground(new Color(219, 234, 254));

        JLabel studentMeta = new JLabel("<html><br><b>PRAVEEN P</b><br>Reg No: 2117250020308<br>OOP &amp; Data Structures</html>");
        studentMeta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        studentMeta.setForeground(new Color(191, 219, 254));

        brandPanel.add(badge);
        brandPanel.add(Box.createVerticalStrut(14));
        brandPanel.add(appTitle);
        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(appDesc);
        brandPanel.add(Box.createVerticalGlue());
        brandPanel.add(studentMeta);

        // Right Login Form Panel
        JPanel formContainer = new JPanel(new GridBagLayout());
        formContainer.setBackground(Color.WHITE);
        formContainer.setBorder(new EmptyBorder(36, 48, 36, 48));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        JLabel welcomeLabel = new JLabel("Welcome Back");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        welcomeLabel.setForeground(UITheme.TEXT_PRIMARY);
        gbc.gridy = 0;
        formContainer.add(welcomeLabel, gbc);

        JLabel subtitle = new JLabel("Sign in to access the Hospital Transcription Portal");
        subtitle.setFont(UITheme.FONT_SUBTITLE);
        subtitle.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 18, 0);
        formContainer.add(subtitle, gbc);

        gbc.insets = new Insets(6, 0, 4, 0);
        gbc.gridy = 2;
        formContainer.add(UITheme.createFieldLabel("Username"), gbc);

        usernameField = UITheme.createTextField();
        usernameField.setText("admin");
        gbc.gridy = 3;
        formContainer.add(usernameField, gbc);

        gbc.gridy = 4;
        formContainer.add(UITheme.createFieldLabel("Password"), gbc);

        passwordField = UITheme.createPasswordField();
        passwordField.setText("admin123");
        gbc.gridy = 5;
        formContainer.add(passwordField, gbc);

        JLabel hintLabel = new JLabel("Demo Credentials: admin / admin123");
        hintLabel.setFont(UITheme.FONT_SMALL);
        hintLabel.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 6;
        gbc.insets = new Insets(2, 0, 14, 0);
        formContainer.add(hintLabel, gbc);

        loginButton = UITheme.createPrimaryButton("Sign In to Dashboard");
        loginButton.setPreferredSize(new Dimension(200, 40));
        gbc.gridy = 7;
        gbc.insets = new Insets(4, 0, 10, 0);
        formContainer.add(loginButton, gbc);

        statusLabel = new JLabel("Ready to connect to MySQL (localhost:3306)");
        statusLabel.setFont(UITheme.FONT_SMALL);
        statusLabel.setForeground(UITheme.TEXT_MUTED);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        gbc.gridy = 8;
        formContainer.add(statusLabel, gbc);

        loginButton.addActionListener(e -> handleLogin());
        getRootPane().setDefaultButton(loginButton);

        root.add(brandPanel, BorderLayout.WEST);
        root.add(formContainer, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            UITheme.showWarning(this, "Please enter both username and password.");
            return;
        }

        if (!validatePortalCredentials(username, password)) {
            statusLabel.setForeground(UITheme.DANGER_FG);
            statusLabel.setText("Invalid username or password.");
            UITheme.showError(this, "Invalid login credentials. Try admin / admin123.");
            return;
        }

        loginButton.setEnabled(false);
        statusLabel.setForeground(UITheme.PRIMARY_BLUE);
        statusLabel.setText("Connecting to MySQL & syncing FIFO Queue...");

        SwingWorker<ServiceContext, Void> worker = new SwingWorker<>() {
            @Override
            protected ServiceContext doInBackground() throws Exception {
                if (!DatabaseConnection.testConnection()) {
                    throw new IllegalStateException(
                            "Could not connect to MySQL at " + DatabaseConnection.getUrl()
                                    + ". Verify MySQL80 is running and config.properties is valid.");
                }
                ServiceContext context = new ServiceContext();
                context.getQueueService().syncQueueFromDatabase();
                return context;
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                try {
                    ServiceContext context = get();
                    dispose();
                    MainFrame mainFrame = new MainFrame(context, username);
                    mainFrame.setVisible(true);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setForeground(UITheme.DANGER_FG);
                    statusLabel.setText("Database connection failed.");
                    UITheme.showError(LoginFrame.this, "Login failed: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    /**
     * Validates portal operator credentials cleanly without hardcoding DB passwords.
     */
    public static boolean validatePortalCredentials(String username, String password) {
        return ("admin".equalsIgnoreCase(username) && "admin123".equals(password))
                || ("praveen".equalsIgnoreCase(username) && "praveen123".equals(password));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.configureLookAndFeel();
            new LoginFrame().setVisible(true);
        });
    }
}
