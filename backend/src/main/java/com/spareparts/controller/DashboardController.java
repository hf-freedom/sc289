package com.spareparts.controller;

import com.spareparts.model.Alert;
import com.spareparts.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        return ResponseEntity.ok(dashboardService.getStatistics());
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<Alert>> getAlerts() {
        return ResponseEntity.ok(dashboardService.getAlerts());
    }

    @GetMapping("/alerts/{type}")
    public ResponseEntity<Map<String, Object>> getAlertsByType(@PathVariable Alert.AlertType type) {
        return ResponseEntity.ok(dashboardService.getAlertsByType(type));
    }

    @PutMapping("/alerts/{id}/resolve")
    public ResponseEntity<Void> resolveAlert(@PathVariable String id) {
        dashboardService.resolveAlert(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/reports/low-stock")
    public ResponseEntity<List<Map<String, Object>>> getLowStockReport() {
        return ResponseEntity.ok(dashboardService.getLowStockReport());
    }

    @GetMapping("/reports/backlog")
    public ResponseEntity<List<Map<String, Object>>> getBacklogReport() {
        return ResponseEntity.ok(dashboardService.getBacklogReport());
    }

    @GetMapping("/reports/purchase-timeout")
    public ResponseEntity<List<Map<String, Object>>> getPurchaseTimeoutReport() {
        return ResponseEntity.ok(dashboardService.getPurchaseTimeoutReport());
    }
}
