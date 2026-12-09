package main;

import ui.LoginFrame;
import ui.theme.UITheme;

import javax.swing.SwingUtilities;

/**
 * Desktop Swing GUI entry point for the Medical Transcription Service System.
 * Preserves console entry point in main.Main while launching the modern hospital GUI.
 */
public class GuiMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.configureLookAndFeel();
            new LoginFrame().setVisible(true);
        });
    }
}
