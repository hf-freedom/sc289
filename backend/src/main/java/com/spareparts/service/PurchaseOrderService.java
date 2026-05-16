package com.spareparts.service;

import com.spareparts.model.PurchaseOrder;
import com.spareparts.model.SparePart;
import com.spareparts.repository.InMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PurchaseOrderService {

    @Autowired
    private InMemoryRepository repository;

    @Autowired
    @Lazy
    private SparePartService sparePartService;

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return repository.findAllPurchaseOrders();
    }

    public Optional<PurchaseOrder> getPurchaseOrderById(String id) {
        return repository.findPurchaseOrderById(id);
    }

    public PurchaseOrder createPurchaseOrder(String sparePartId, int quantity) {
        PurchaseOrder po = new PurchaseOrder();
        po.setSparePartId(sparePartId);
        po.setQuantity(quantity);
        po.setStatus(PurchaseOrder.Status.PENDING);
        return repository.savePurchaseOrder(po);
    }

    public PurchaseOrder updatePurchaseOrderStatus(String id, PurchaseOrder.Status status) {
        Optional<PurchaseOrder> poOpt = repository.findPurchaseOrderById(id);
        if (poOpt.isPresent()) {
            PurchaseOrder po = poOpt.get();
            po.setStatus(status);
            return repository.savePurchaseOrder(po);
        }
        throw new RuntimeException("采购单不存在: " + id);
    }

    public void confirmArrival(String id) {
        Optional<PurchaseOrder> poOpt = repository.findPurchaseOrderById(id);
        if (!poOpt.isPresent()) {
            throw new RuntimeException("采购单不存在: " + id);
        }

        PurchaseOrder po = poOpt.get();
        po.setStatus(PurchaseOrder.Status.ARRIVED);
        repository.savePurchaseOrder(po);

        sparePartService.stockIn(po.getSparePartId(), po.getQuantity());
    }

    public List<PurchaseOrder> getPendingPurchaseOrders() {
        return repository.findPendingPurchaseOrders();
    }

    public List<PurchaseOrder> getTimeoutPurchaseOrders() {
        return repository.findAllPurchaseOrders().stream()
                .filter(PurchaseOrder::isTimeout)
                .filter(po -> po.getStatus() != PurchaseOrder.Status.ARRIVED)
                .filter(po -> po.getStatus() != PurchaseOrder.Status.CANCELLED)
                .collect(java.util.stream.Collectors.toList());
    }

    public void cancelPurchaseOrder(String id) {
        Optional<PurchaseOrder> poOpt = repository.findPurchaseOrderById(id);
        if (poOpt.isPresent()) {
            PurchaseOrder po = poOpt.get();
            po.setStatus(PurchaseOrder.Status.CANCELLED);
            repository.savePurchaseOrder(po);
        }
    }
}
