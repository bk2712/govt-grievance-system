package com.example.demo.dto.analytics;

import java.util.List;
import java.util.Map;

public record AnalyticsOverview(
        long totalGrievances,
        long openGrievances,
        long resolvedGrievances,
        long rejectedGrievances,
        double avgResolutionHours,
        Map<String, Long> byStatus,
        Map<String, Long> byPriority,
        List<DepartmentCount> byDepartment
) {
    public record DepartmentCount(Integer departmentId, String departmentName, long count) {}
}
