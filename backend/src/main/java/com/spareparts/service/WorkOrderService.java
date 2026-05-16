package com.spareparts.service;

import com.spareparts.model.*;
import com.spareparts.repository.InMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WorkOrderService {

    @Autowired
    private InMemoryRepository repository;

    @Autowired
    @Lazy
    private SparePartService sparePartService;

    public List<WorkOrder> getAllWorkOrders() {
        return repository.findAllWorkOrders();
    }

    public Optional<WorkOrder> getWorkOrderById(String id) {
        return repository.findWorkOrderById(id);
    }

    public WorkOrder createWorkOrder(WorkOrder workOrder) {
        workOrder.setStatus(WorkOrder.Status.PENDING);
        repository.saveWorkOrder(workOrder);

        for (WorkOrderSparePart wosp : workOrder.getSpareParts()) {
            reserveForWorkOrderSparePart(workOrder, wosp);
        }

        return repository.saveWorkOrder(workOrder);
    }

    private void reserveForWorkOrderSparePart(WorkOrder workOrder, WorkOrderSparePart wosp) {
        String sparePartId = wosp.getSparePartId();
        int needed = wosp.getQuantity();

        if (sparePartService.reserveSparePart(sparePartId, needed)) {
            wosp.setReservedQuantity(needed);
            wosp.setStatus(WorkOrderSparePart.ReservationStatus.RESERVED);
        } else {
            List<SparePart> substitutes = sparePartService.findAvailableSubstitutes(sparePartId, needed);
            if (!substitutes.isEmpty()) {
                SparePart sub = substitutes.get(0);
                if (sparePartService.reserveSparePart(sub.getId(), needed)) {
                    wosp.setSparePartId(sub.getId());
                    wosp.setReservedQuantity(needed);
                    wosp.setStatus(WorkOrderSparePart.ReservationStatus.RESERVED);
                } else {
                    handleReservationFailure(workOrder, wosp);
                }
            } else {
                handleReservationFailure(workOrder, wosp);
            }
        }
    }

    private void handleReservationFailure(WorkOrder workOrder, WorkOrderSparePart wosp) {
        sparePartService.triggerPurchaseIfNeeded(wosp.getSparePartId(), wosp.getQuantity());
        wosp.setReservedQuantity(0);
        wosp.setStatus(WorkOrderSparePart.ReservationStatus.WAITING);

        Alert alert = new Alert(
                Alert.AlertType.LOW_STOCK,
                "工单 " + workOrder.getCode() + " 所需备件库存不足，已触发采购",
                workOrder.getId()
        );
        repository.saveAlert(alert);
    }

    public WorkOrder updateWorkOrder(String id, WorkOrder updatedOrder) {
        Optional<WorkOrder> existingOpt = repository.findWorkOrderById(id);
        if (existingOpt.isPresent()) {
            WorkOrder existing = existingOpt.get();
            existing.setTitle(updatedOrder.getTitle());
            existing.setDescription(updatedOrder.getDescription());
            existing.setPriority(updatedOrder.getPriority());
            return repository.saveWorkOrder(existing);
        }
        throw new RuntimeException("工单不存在: " + id);
    }

    public WorkOrder cancelWorkOrder(String id) {
        Optional<WorkOrder> woOpt = repository.findWorkOrderById(id);
        if (!woOpt.isPresent()) {
            throw new RuntimeException("工单不存在: " + id);
        }

        WorkOrder workOrder = woOpt.get();
        if (workOrder.getStatus() == WorkOrder.Status.COMPLETED) {
            throw new RuntimeException("已完成的工单无法取消");
        }

        for (WorkOrderSparePart wosp : workOrder.getSpareParts()) {
            sparePartService.releaseReservation(wosp.getSparePartId(), wosp.getReservedQuantity());
        }

        workOrder.setStatus(WorkOrder.Status.CANCELLED);
        return repository.saveWorkOrder(workOrder);
    }

    public WorkOrder completeWorkOrder(String id) {
        Optional<WorkOrder> woOpt = repository.findWorkOrderById(id);
        if (!woOpt.isPresent()) {
            throw new RuntimeException("工单不存在: " + id);
        }

        WorkOrder workOrder = woOpt.get();

        for (WorkOrderSparePart wosp : workOrder.getSpareParts()) {
            sparePartService.consumeSparePart(wosp.getSparePartId(), wosp.getQuantity());
        }

        workOrder.setStatus(WorkOrder.Status.COMPLETED);
        return repository.saveWorkOrder(workOrder);
    }

    public WorkOrder startWorkOrder(String id) {
        Optional<WorkOrder> woOpt = repository.findWorkOrderById(id);
        if (!woOpt.isPresent()) {
            throw new RuntimeException("工单不存在: " + id);
        }

        WorkOrder workOrder = woOpt.get();
        if (workOrder.getStatus() != WorkOrder.Status.PENDING) {
            throw new RuntimeException("只有待处理的工单才能开始");
        }

        boolean allReserved = workOrder.getSpareParts().stream()
                .allMatch(sp -> sp.getStatus() == WorkOrderSparePart.ReservationStatus.RESERVED ||
                               sp.getStatus() == WorkOrderSparePart.ReservationStatus.FULFILLED);

        if (!allReserved) {
            throw new RuntimeException("备件未完全预占，无法开始工单");
        }

        workOrder.setStatus(WorkOrder.Status.IN_PROGRESS);
        return repository.saveWorkOrder(workOrder);
    }

    public WorkOrder preemptForUrgent(String urgentOrderId) {
        Optional<WorkOrder> urgentOpt = repository.findWorkOrderById(urgentOrderId);
        if (!urgentOpt.isPresent()) {
            throw new RuntimeException("工单不存在: " + urgentOrderId);
        }

        WorkOrder urgentOrder = urgentOpt.get();
        if (urgentOrder.getPriority() != WorkOrder.Priority.URGENT) {
            throw new RuntimeException("只有紧急工单可以抢占");
        }

        for (WorkOrderSparePart urgentSp : urgentOrder.getSpareParts()) {
            if (urgentSp.getStatus() != WorkOrderSparePart.ReservationStatus.RESERVED) {
                preemptSparePartFromNormalOrders(urgentOrder, urgentSp);
            }
        }

        return repository.saveWorkOrder(urgentOrder);
    }

    private void preemptSparePartFromNormalOrders(WorkOrder urgentOrder, WorkOrderSparePart urgentSp) {
        List<WorkOrder> normalOrders = repository.findAllWorkOrders().stream()
                .filter(wo -> wo.getPriority() == WorkOrder.Priority.NORMAL)
                .filter(wo -> wo.getStatus() == WorkOrder.Status.PENDING ||
                             wo.getStatus() == WorkOrder.Status.IN_PROGRESS)
                .collect(Collectors.toList());

        for (WorkOrder normalOrder : normalOrders) {
            for (WorkOrderSparePart normalSp : normalOrder.getSpareParts()) {
                if (normalSp.getSparePartId().equals(urgentSp.getSparePartId()) &&
                    normalSp.getReservedQuantity() > 0) {

                    int canPreempt = Math.min(normalSp.getReservedQuantity(), urgentSp.getQuantity());

                    sparePartService.releaseReservation(normalSp.getSparePartId(), canPreempt);
                    sparePartService.reserveSparePart(urgentSp.getSparePartId(), canPreempt);

                    int remaining = urgentSp.getQuantity() - canPreempt;
                    if (remaining <= 0) {
                        urgentSp.setReservedQuantity(urgentSp.getQuantity());
                        urgentSp.setStatus(WorkOrderSparePart.ReservationStatus.RESERVED);
                        normalSp.setReservedQuantity(normalSp.getReservedQuantity() - canPreempt);
                        normalSp.setPreempted(true);

                        Alert alert = new Alert(
                                Alert.AlertType.WORK_ORDER_PREEMPTED,
                                "工单 " + normalOrder.getCode() + " 被紧急工单 " + urgentOrder.getCode() + " 抢占备件",
                                normalOrder.getId()
                        );
                        repository.saveAlert(alert);
                        return;
                    }

                    normalSp.setReservedQuantity(normalSp.getReservedQuantity() - canPreempt);
                    normalSp.setPreempted(true);
                }
            }
        }
    }

    public void autoFulfillWaitingOrders() {
        List<WorkOrder> waitingOrders = repository.findWaitingWorkOrders();

        for (WorkOrder order : waitingOrders) {
            boolean updated = false;

            for (WorkOrderSparePart wosp : order.getSpareParts()) {
                if (wosp.getStatus() == WorkOrderSparePart.ReservationStatus.WAITING) {
                    if (sparePartService.reserveSparePart(wosp.getSparePartId(), wosp.getQuantity())) {
                        wosp.setReservedQuantity(wosp.getQuantity());
                        wosp.setStatus(WorkOrderSparePart.ReservationStatus.RESERVED);
                        updated = true;
                    }
                }
            }

            if (updated) {
                repository.saveWorkOrder(order);
            }
        }
    }

    public List<WorkOrder> getBackloggedOrders() {
        return repository.findAllWorkOrders().stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.PENDING)
                .filter(wo -> {
                    Duration duration = Duration.between(wo.getCreateTime(), LocalDateTime.now());
                    return duration.toHours() > 24;
                })
                .collect(Collectors.toList());
    }

    public Map<String, Object> getMaintenanceRecommendation(String sparePartId, int quantity) {
        Map<String, Object> recommendation = new HashMap<>();

        Optional<SparePart> originalOpt = sparePartService.getSparePartById(sparePartId);
        if (!originalOpt.isPresent()) {
            throw new RuntimeException("备件不存在: " + sparePartId);
        }

        SparePart original = originalOpt.get();
        recommendation.put("originalSparePart", original);

        List<SparePart> substitutes = sparePartService.getSubstitutes(sparePartId);
        List<Map<String, Object>> options = new ArrayList<>();

        Map<String, Object> originalOption = new HashMap<>();
        originalOption.put("sparePart", original);
        originalOption.put("available", original.getAvailableQuantity() >= quantity);
        originalOption.put("price", 0);
        originalOption.put("isOriginal", true);
        options.add(originalOption);

        for (SparePart sub : substitutes) {
            Map<String, Object> subOption = new HashMap<>();
            subOption.put("sparePart", sub);
            subOption.put("available", sub.getAvailableQuantity() >= quantity);
            subOption.put("price", 0);
            subOption.put("isOriginal", false);
            options.add(subOption);
        }

        recommendation.put("options", options);
        recommendation.put("recommendedOption", options.stream()
                .filter(opt -> (boolean) opt.get("available"))
                .findFirst()
                .orElse(null));

        return recommendation;
    }
}
