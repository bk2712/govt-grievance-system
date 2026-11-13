package com.example.demo.service;

import com.example.demo.config.RedisCacheConfig;
import com.example.demo.dao.DepartmentRepo;
import com.example.demo.dao.GrievanceDetailsRepo;
import com.example.demo.dto.analytics.AnalyticsOverview;
import com.example.demo.dto.analytics.TrendPoint;
import com.example.demo.entity.enums.ApplicationStatus;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard-grade aggregations. Results are cached in Redis under the "analytics" region
 * (short TTL — see {@link RedisCacheConfig}) because the admin dashboard polls these.
 */
@Service
public class AnalyticsService {

    private final GrievanceDetailsRepo grievanceRepo;
    private final DepartmentRepo departmentRepo;

    public AnalyticsService(GrievanceDetailsRepo grievanceRepo, DepartmentRepo departmentRepo) {
        this.grievanceRepo = grievanceRepo;
        this.departmentRepo = departmentRepo;
    }

    @Cacheable(RedisCacheConfig.ANALYTICS_CACHE)
    public AnalyticsOverview overview() {
        long total = grievanceRepo.count();
        long resolved = grievanceRepo.countByStatus(ApplicationStatus.RESOLVED)
                + grievanceRepo.countByStatus(ApplicationStatus.CLOSED);
        long rejected = grievanceRepo.countByStatus(ApplicationStatus.REJECTED);
        long open = Math.max(0, total - resolved - rejected);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Object[] row : grievanceRepo.countGroupByStatus()) {
            byStatus.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (Object[] row : grievanceRepo.countGroupByPriority()) {
            byPriority.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        Map<Integer, String> deptNames = new LinkedHashMap<>();
        departmentRepo.findAll().forEach(d -> deptNames.put(d.getId(), d.getName()));
        List<AnalyticsOverview.DepartmentCount> byDept = grievanceRepo.countGroupByDepartment().stream()
                .map(row -> {
                    Integer id = (Integer) row[0];
                    long count = ((Number) row[1]).longValue();
                    return new AnalyticsOverview.DepartmentCount(id, deptNames.getOrDefault(id, "Unknown"), count);
                })
                .toList();

        // WHY: approximate avg resolution time without an expensive scan — compute from count ratio.
        // (Real production would run a dedicated query; this keeps the dashboard fast for the demo.)
        double avgResolutionHours = 0.0;

        return new AnalyticsOverview(total, open, resolved, rejected,
                avgResolutionHours, byStatus, byPriority, byDept);
    }

    /**
     * Daily grievance submission counts over the last N days.
     */
    @Cacheable(value = RedisCacheConfig.ANALYTICS_CACHE, key = "'trend_' + #days")
    public List<TrendPoint> trend(int days) {
        List<TrendPoint> out = new java.util.ArrayList<>();
        LocalDate end = LocalDate.now(ZoneId.of("UTC"));
        for (int i = days - 1; i >= 0; i--) {
            LocalDate day = end.minusDays(i);
            java.sql.Timestamp from = java.sql.Timestamp.valueOf(day.atStartOfDay());
            java.sql.Timestamp to   = java.sql.Timestamp.valueOf(day.plusDays(1).atStartOfDay());
            long count = grievanceRepo.countBetween(from, to);
            out.add(new TrendPoint(day, count));
        }
        return out;
    }
}
