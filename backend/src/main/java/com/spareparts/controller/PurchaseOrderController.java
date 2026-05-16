package com.spareparts.controller;

import com.spareparts.model.PurchaseOrder;
import com.spareparts.service.PurchaseOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/purchase-orders")
@CrossOrigin(origins = "*")
public class PurchaseOrderController {

    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<List<PurchaseOrder>> getAllPurchaseOrders() {
        return ResponseEntity.ok(purchaseOrderService.getAllPurchaseOrders());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrder> getPurchaseOrderById(@PathVariable String id) {
        return ResponseEntity.ok(purchaseOrderService.getPurchaseOrderById(id).orElse(null));
    }

    @PostMapping
    public ResponseEntity<PurchaseOrder> createPurchaseOrder(@RequestBody Map<String, Object> request) {
        String sparePartId = (String) request.get("sparePartId");
        int quantity = (int) request.get("quantity");
        return ResponseEntity.ok(purchaseOrderService.createPurchaseOrder(sparePartId, quantity));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<PurchaseOrder> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {
        PurchaseOrder.Status status = PurchaseOrder.Status.valueOf(request.get("status"));
        return ResponseEntity.ok(purchaseOrderService.updatePurchaseOrderStatus(id, status));
    }

    @PostMapping("/{id}/arrival")
    public ResponseEntity<Void> confirmArrival(@PathVariable String id) {
        purchaseOrderService.confirmArrival(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelPurchaseOrder(@PathVariable String id) {
        purchaseOrderService.cancelPurchaseOrder(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/pending")
    public ResponseEntity<List<PurchaseOrder>> getPendingPurchaseOrders() {
        return ResponseEntity.ok(purchaseOrderService.getPendingPurchaseOrders());
    }

    @GetMapping("/timeout")
    public ResponseEntity<List<PurchaseOrder>> getTimeoutPurchaseOrders() {
        return ResponseEntity.ok(purchaseOrderService.getTimeoutPurchaseOrders());
    }
}
