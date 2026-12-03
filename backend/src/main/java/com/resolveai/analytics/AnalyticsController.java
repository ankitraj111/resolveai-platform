package com.resolveai.analytics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Organization-scoped dashboard analytics endpoints.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    public AnalyticsDtos.AnalyticsOverview overview() {
        return analyticsService.getOverview();
    }

    @GetMapping("/tickets-by-category")
    public List<AnalyticsDtos.CategoryMetric> byCategory() {
        return analyticsService.getByCategory();
    }

    @GetMapping("/tickets-by-priority")
    public List<AnalyticsDtos.PriorityMetric> byPriority() {
        return analyticsService.getByPriority();
    }
}
