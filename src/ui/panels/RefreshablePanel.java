package ui.panels;

/**
 * Contract for Swing panels that load and refresh data from MySQL asynchronously.
 */
public interface RefreshablePanel {

    /**
     * Reloads panel data from backend services using a SwingWorker.
     */
    void refreshData();
}
