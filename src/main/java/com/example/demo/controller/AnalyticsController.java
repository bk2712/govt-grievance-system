package com.example.demo.controller;

import com.example.demo.dto.analytics.AnalyticsOverview;
import com.example.demo.dto.analytics.TrendPoint;
import com.example.demo.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasAnyRole('OFFICER','ADMIN')")
@Tag(name = "analytics", description = "Dashboards for officer / admin")
@SecurityRequirement(name = "bearer-jwt")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Totals + by-status/priority/department breakdown")
    @GetMapping("/overview")
    public AnalyticsOverview overview() {
        return analyticsService.overview();
    }

    @Operation(summary = "Daily submission count over the last N days (default 30)")
    @GetMapping("/trend")
    public List<TrendPoint> trend(@RequestParam(defaultValue = "30") int days) {
        return analyticsService.trend(Math.min(Math.max(days, 1), 365));
    }
}
