package com.library.service;

import com.library.model.DashboardStats;
import com.library.repository.DashboardRepository;

import java.util.List;

/**
 * SRP service dedicated solely to dashboard statistics and reporting queries.
 */
public class ReportService {

    private final DashboardRepository dashboardRepository;

    public ReportService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public DashboardStats loadDashboardStats() {
        return dashboardRepository.loadDashboardStats();
    }

    public List<String[]> loadMemberActivityReport() {
        return dashboardRepository.loadMemberActivityReport();
    }
}
