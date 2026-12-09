package service;

import dao.DashboardDAO;
import exception.DatabaseOperationException;
import model.DashboardStats;

/**
 * Retrieves real-time summary statistics for the Dashboard view.
 */
public class DashboardService {

    private final DashboardDAO dashboardDAO;

    public DashboardService() {
        this.dashboardDAO = new DashboardDAO();
    }

    public DashboardStats getDashboardStats() throws DatabaseOperationException {
        return dashboardDAO.fetchDashboardStats();
    }
}
