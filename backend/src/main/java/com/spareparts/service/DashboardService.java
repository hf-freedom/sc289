package com.spareparts.service;

import com.spareparts.model.*;
import com.spareparts.repository.InMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private InMemoryRepository repository;

    @Autowired
    private SparePartService sparePartService;

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private PurchaseOrderService purchaseOrderService;

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        List<SparePart> allSpareParts = repository.findAllSpareParts();
        List<WorkOrder> allWorkOrders = repository.findAllWorkOrders();
        List<PurchaseOrder> allPurchaseOrders = repository.findAllPurchaseOrders();

        stats.put("totalSpareParts", allSpareParts.size());
        stats.put("lowStockCount", sparePartService.getLowStockSpareParts().size());
        stats.put("overStockCount", allSpareParts.stream().filter(SparePart::isOverStock).count());

        stats.put("totalWorkOrders", allWorkOrders.size());
        stats.put("pendingWorkOrders", allWorkOrders.stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.PENDING).count());
        stats.put("inProgressWorkOrders", allWorkOrders.stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.IN_PROGRESS).count());
        stats.put("completedWorkOrders", allWorkOrders.stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.COMPLETED).count());
        stats.put("urgentWorkOrders", allWorkOrders.stream()
                .filter(wo -> wo.getPriority() == WorkOrder.Priority.URGENT &&
                            wo.getStatus() != WorkOrder.Status.COMPLETED &&
                            wo.getStatus() != WorkOrder.Status.CANCELLED).count());

        stats.put("totalPurchaseOrders", allPurchaseOrders.size());
        stats.put("pendingPurchaseOrders", allPurchaseOrders.stream()
                .filter(po -> po.getStatus() == PurchaseOrder.Status.PENDING ||
                            po.getStatus() == PurchaseOrder.Status.PURCHASING).count());
        stats.put("timeoutPurchaseOrders", purchaseOrderService.getTimeoutPurchaseOrders().size());

        stats.put("backloggedWorkOrders", workOrderService.getBackloggedOrders().size());

        List<Alert> alerts = repository.findUnresolvedAlerts();
        stats.put("totalAlerts", alerts.size());

        return stats;
    }

    public List<Alert> getAlerts() {
        return repository.findUnresolvedAlerts();
    }

    public Map<String, Object> getAlertsByType(Alert.AlertType type) {
        List<Alert> filtered = repository.findUnresolvedAlerts().stream()
                .filter(a -> a.getType() == type)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("type", type);
        result.put("count", filtered.size());
        result.put("alerts", filtered);
        return result;
    }

    public void resolveAlert(String alertId) {
        repository.findAllAlerts().stream()
                .filter(a -> a.getId().equals(alertId))
                .findFirst()
                .ifPresent(a -> a.setResolved(true));
    }

    public List<Map<String, Object>> getLowStockReport() {
        return sparePartService.getLowStockSpareParts().stream()
                .map(sp -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("sparePartId", sp.getId());
                    item.put("code", sp.getCode());
                    item.put("name", sp.getName());
                    item.put("currentStock", sp.getQuantity());
                    item.put("safetyStock", sp.getSafetyStock());
                    item.put("availableQuantity", sp.getAvailableQuantity());
                    item.put("shortage", sp.getSafetyStock() - sp.getAvailableQuantity());
                    return item;
                })
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getBacklogReport() {
        return workOrderService.getBackloggedOrders().stream()
                .map(wo -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("workOrderId", wo.getId());
                    item.put("code", wo.getCode());
                    item.put("title", wo.getTitle());
                    item.put("createTime", wo.getCreateTime());
                    item.put("status", wo.getStatus());
                    item.put("hoursWaiting", java.time.Duration.between(
                            wo.getCreateTime(), java.time.LocalDateTime.now()).toHours());
                    return item;
                })
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getPurchaseTimeoutReport() {
        return purchaseOrderService.getTimeoutPurchaseOrders().stream()
                .map(po -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("purchaseOrderId", po.getId());
                    item.put("code", po.getCode());
                    item.put("sparePartId", po.getSparePartId());
                    item.put("quantity", po.getQuantity());
                    item.put("status", po.getStatus());
                    item.put("createTime", po.getCreateTime());
                    item.put("hoursElapsed", java.time.Duration.between(
                            po.getCreateTime(), java.time.LocalDateTime.now()).toHours());
                    return item;
                })
                .collect(Collectors.toList());
    }
}
