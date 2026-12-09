package ui.theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Centralized hospital blue-and-white theme, typography, and Swing component builders.
 */
public final class UITheme {

    // Core Hospital Palette
    public static final Color SIDEBAR_BG = new Color(15, 41, 66);         // #0F2942
    public static final Color SIDEBAR_HOVER = new Color(23, 59, 94);      // #173B5E
    public static final Color SIDEBAR_ACTIVE = new Color(29, 78, 137);    // #1D4E89
    public static final Color PRIMARY_BLUE = new Color(21, 94, 175);      // #155EAF
    public static final Color PRIMARY_BLUE_HOVER = new Color(16, 74, 140);
    public static final Color ACCENT_TEAL = new Color(2, 132, 199);       // #0284C7
    public static final Color CANVAS_BG = new Color(244, 247, 251);       // #F4F7FB
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER_LIGHT = new Color(220, 228, 240);    // #DCE4F0
    public static final Color TABLE_ALT_ROW = new Color(248, 250, 253);
    public static final Color TABLE_SELECTION = new Color(219, 234, 254); // #DBEAFE
    public static final Color TEXT_PRIMARY = new Color(30, 41, 59);       // #1E293B
    public static final Color TEXT_MUTED = new Color(100, 116, 139);      // #64748B

    // Semantic Status Colors
    public static final Color SUCCESS_FG = new Color(21, 128, 61);
    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    public static final Color WARNING_FG = new Color(180, 83, 9);
    public static final Color WARNING_BG = new Color(254, 243, 199);
    public static final Color DANGER_FG = new Color(185, 28, 28);
    public static final Color DANGER_BG = new Color(254, 226, 226);
    public static final Color INFO_FG = new Color(3, 105, 161);
    public static final Color INFO_BG = new Color(224, 242, 254);

    // Consistent Typography
    private static final String FONT_FAMILY = "Segoe UI";
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_SECTION = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_CARD_VALUE = new Font(FONT_FAMILY, Font.BOLD, 28);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_BUTTON = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);

    private UITheme() {
    }

    /**
     * Configures a clean modern Look & Feel before creating Swing frames.
     */
    public static void configureLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
            UIManager.put("control", CANVAS_BG);
            UIManager.put("nimbusBase", PRIMARY_BLUE);
            UIManager.put("nimbusFocus", ACCENT_TEAL);
            UIManager.put("Table.font", FONT_BODY);
            UIManager.put("OptionPane.messageFont", FONT_BODY);
            UIManager.put("OptionPane.buttonFont", FONT_BUTTON);
        } catch (Exception ignored) {
            // Fall back safely to default L&F
        }
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(16, 18, 16, 18)
        ));
        return panel;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY_BLUE, PRIMARY_BLUE_HOVER, Color.WHITE, null);
    }

    public static JButton createAccentButton(String text) {
        return createStyledButton(text, ACCENT_TEAL, new Color(3, 105, 161), Color.WHITE, null);
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, new Color(22, 163, 74), new Color(21, 128, 61), Color.WHITE, null);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, new Color(220, 38, 38), new Color(185, 28, 28), Color.WHITE, null);
    }

    public static JButton createSecondaryButton(String text) {
        return createStyledButton(text, Color.WHITE, new Color(241, 245, 249), TEXT_PRIMARY, BORDER_LIGHT);
    }

    private static JButton createStyledButton(String text, Color bg, Color hoverBg, Color fg, Color borderColor) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Border inner = new EmptyBorder(8, 15, 8, 15);
        btn.setBorder(borderColor != null
                ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(borderColor, 1), inner)
                : inner);
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    public static JTextField createTextField() {
        JTextField field = new JTextField();
        styleInputField(field);
        return field;
    }

    public static JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        styleInputField(field);
        return field;
    }

    public static void styleInputField(JComponent field) {
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(6, 10, 6, 10)
        ));
        field.setPreferredSize(new Dimension(200, 34));
    }

    public static <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(FONT_BODY);
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_PRIMARY);
        box.setPreferredSize(new Dimension(200, 34));
        return box;
    }

    public static JTextArea createTextArea(int rows) {
        JTextArea area = new JTextArea(rows, 25);
        area.setFont(FONT_BODY);
        area.setForeground(TEXT_PRIMARY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        return area;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_BODY_BOLD);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static JLabel createSectionHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SECTION);
        label.setForeground(PRIMARY_BLUE);
        return label;
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(32);
        table.setShowGrid(true);
        table.setGridColor(new Color(236, 241, 248));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(TABLE_SELECTION);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BODY_BOLD);
        header.setBackground(new Color(235, 242, 252));
        header.setForeground(SIDEBAR_BG);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer stripedRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : TABLE_ALT_ROW);
                    c.setForeground(TEXT_PRIMARY);
                }
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, stripedRenderer);
        table.setDefaultRenderer(Integer.class, stripedRenderer);
    }

    /**
     * Renders status column values as colored hospital pills.
     */
    public static DefaultTableCellRenderer createStatusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
                String status = value == null ? "" : value.toString().toUpperCase();

                if (isSelected) {
                    label.setBackground(TABLE_SELECTION);
                    label.setForeground(TEXT_PRIMARY);
                    return label;
                }

                switch (status) {
                    case "AVAILABLE", "COMPLETED" -> {
                        label.setBackground(SUCCESS_BG);
                        label.setForeground(SUCCESS_FG);
                    }
                    case "PENDING", "QUEUED", "SUBMITTED", "NORMAL" -> {
                        label.setBackground(INFO_BG);
                        label.setForeground(INFO_FG);
                    }
                    case "IN_PROGRESS", "BUSY", "HIGH" -> {
                        label.setBackground(WARNING_BG);
                        label.setForeground(WARNING_FG);
                    }
                    case "ON_LEAVE", "CANCELLED", "URGENT" -> {
                        label.setBackground(DANGER_BG);
                        label.setForeground(DANGER_FG);
                    }
                    default -> {
                        label.setBackground(row % 2 == 0 ? Color.WHITE : TABLE_ALT_ROW);
                        label.setForeground(TEXT_PRIMARY);
                    }
                }
                return label;
            }
        };
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirmAction(Component parent, String message, String title) {
        int result = JOptionPane.showConfirmDialog(
                parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }
}
