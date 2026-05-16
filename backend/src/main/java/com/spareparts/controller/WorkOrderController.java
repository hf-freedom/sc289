package com.spareparts.controller;

import com.spareparts.model.WorkOrder;
import com.spareparts.model.WorkOrderSparePart;
import com.spareparts.service.WorkOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/work-orders")
@CrossOrigin(origins = "*")
public class WorkOrderController {

    @Autowired
    private WorkOrderService workOrderService;

    @GetMapping
    public ResponseEntity<List<WorkOrder>> getAllWorkOrders() {
        return ResponseEntity.ok(workOrderService.getAllWorkOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkOrder> getWorkOrderById(@PathVariable String id) {
        return ResponseEntity.ok(workOrderService.getWorkOrderById(id).orElse(null));
    }

    @PostMapping
    public ResponseEntity<WorkOrder> createWorkOrder(@RequestBody WorkOrder workOrder) {
        return ResponseEntity.ok(workOrderService.createWorkOrder(workOrder));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkOrder> updateWorkOrder(
            @PathVariable String id,
            @RequestBody WorkOrder workOrder) {
        return ResponseEntity.ok(workOrderService.updateWorkOrder(id, workOrder));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<WorkOrder> cancelWorkOrder(@PathVariable String id) {
        return ResponseEntity.ok(workOrderService.cancelWorkOrder(id));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<WorkOrder> completeWorkOrder(@PathVariable String id) {
        return ResponseEntity.ok(workOrderService.completeWorkOrder(id));
    }

    @PutMapping("/{id}/start")
    public ResponseEntity<WorkOrder> startWorkOrder(@PathVariable String id) {
        return ResponseEntity.ok(workOrderService.startWorkOrder(id));
    }

    @PutMapping("/{id}/preempt")
    public ResponseEntity<WorkOrder> preemptForUrgent(@PathVariable String id) {
        return ResponseEntity.ok(workOrderService.preemptForUrgent(id));
    }

    @GetMapping("/backlog")
    public ResponseEntity<List<WorkOrder>> getBackloggedOrders() {
        return ResponseEntity.ok(workOrderService.getBackloggedOrders());
    }

    @GetMapping("/recommendation")
    public ResponseEntity<Map<String, Object>> getRecommendation(
            @RequestParam String sparePartId,
            @RequestParam int quantity) {
        return ResponseEntity.ok(workOrderService.getMaintenanceRecommendation(sparePartId, quantity));
    }
}
