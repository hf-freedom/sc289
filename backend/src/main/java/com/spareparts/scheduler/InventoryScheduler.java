package com.spareparts.scheduler;

import com.spareparts.model.Alert;
import com.spareparts.model.SparePart;
import com.spareparts.model.PurchaseOrder;
import com.spareparts.model.WorkOrder;
import com.spareparts.repository.InMemoryRepository;
import com.spareparts.service.SparePartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class InventoryScheduler {

    @Autowired
    private InMemoryRepository repository;

    @Autowired
    private SparePartService sparePartService;

    @PostConstruct
    public void init() {
        checkLowStock();
        checkBacklog();
        checkPurchaseTimeout();
    }

    @Scheduled(fixedRate = 60000)
    public void checkLowStock() {
        List<SparePart> lowStockParts = sparePartService.getLowStockSpareParts();

        for (SparePart sp : lowStockParts) {
            boolean exists = repository.findUnresolvedAlerts().stream()
                    .anyMatch(a -> a.getType() == Alert.AlertType.LOW_STOCK &&
                                  a.getRelatedId().equals(sp.getId()));

            if (!exists) {
                Alert alert = new Alert(
                        Alert.AlertType.LOW_STOCK,
                        "备件 " + sp.getName() + " (编码: " + sp.getCode() + ") 库存低于安全库存，当前可用: " + sp.getAvailableQuantity() + ", 安全库存: " + sp.getSafetyStock(),
                        sp.getId()
                );
                repository.saveAlert(alert);
            }
        }
    }

    @Scheduled(fixedRate = 300000)
    public void checkBacklog() {
        List<WorkOrder> backlogOrders = repository.findAllWorkOrders().stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.PENDING)
                .filter(wo -> {
                    Duration duration = Duration.between(wo.getCreateTime(), LocalDateTime.now());
                    return duration.toHours() > 24;
                })
                .collect(java.util.stream.Collectors.toList());

        for (WorkOrder wo : backlogOrders) {
            boolean exists = repository.findUnresolvedAlerts().stream()
                    .anyMatch(a -> a.getType() == Alert.AlertType.BACKLOG &&
                                  a.getRelatedId().equals(wo.getId()));

            if (!exists) {
                long hours = Duration.between(wo.getCreateTime(), LocalDateTime.now()).toHours();
                Alert alert = new Alert(
                        Alert.AlertType.BACKLOG,
                        "工单 " + wo.getCode() + " (标题: " + wo.getTitle() + ") 已等待 " + hours + " 小时未处理",
                        wo.getId()
                );
                repository.saveAlert(alert);
            }
        }
    }

    @Scheduled(fixedRate = 600000)
    public void checkPurchaseTimeout() {
        List<PurchaseOrder> allPurchaseOrders = repository.findAllPurchaseOrders();

        for (PurchaseOrder po : allPurchaseOrders) {
            if (po.getStatus() == PurchaseOrder.Status.PENDING ||
                po.getStatus() == PurchaseOrder.Status.PURCHASING) {

                Duration duration = Duration.between(po.getCreateTime(), LocalDateTime.now());

                if (duration.toHours() > 48) {
                    boolean exists = repository.findUnresolvedAlerts().stream()
                            .anyMatch(a -> a.getType() == Alert.AlertType.PURCHASE_TIMEOUT &&
                                          a.getRelatedId().equals(po.getId()));

                    if (!exists) {
                        Alert alert = new Alert(
                                Alert.AlertType.PURCHASE_TIMEOUT,
                                "采购单 " + po.getCode() + " 已超时 " + (duration.toHours() - 48) + " 小时未到货",
                                po.getId()
                        );
                        repository.saveAlert(alert);
                    }
                }
            }
        }
    }

    @Scheduled(fixedRate = 3600000)
    public void cleanupOldAlerts() {
        repository.findAllAlerts().stream()
                .filter(a -> !a.isResolved())
                .filter(a -> {
                    Duration duration = Duration.between(a.getCreateTime(), LocalDateTime.now());
                    return duration.toDays() > 30;
                })
                .forEach(a -> a.setResolved(true));
    }
}
