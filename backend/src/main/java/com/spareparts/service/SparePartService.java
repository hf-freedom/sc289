package com.spareparts.service;

import com.spareparts.model.SparePart;
import com.spareparts.model.WorkOrderSparePart;
import com.spareparts.repository.InMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SparePartService {

    @Autowired
    private InMemoryRepository repository;

    @Autowired
    @Lazy
    private PurchaseOrderService purchaseOrderService;

    @Autowired
    @Lazy
    private WorkOrderService workOrderService;

    public List<SparePart> getAllSpareParts() {
        return repository.findAllSpareParts();
    }

    public Optional<SparePart> getSparePartById(String id) {
        return repository.findSparePartById(id);
    }

    public SparePart createSparePart(SparePart sparePart) {
        sparePart.setReservedQuantity(0);
        return repository.saveSparePart(sparePart);
    }

    public SparePart updateSparePart(String id, SparePart sparePart) {
        Optional<SparePart> existing = repository.findSparePartById(id);
        if (existing.isPresent()) {
            SparePart sp = existing.get();
            sp.setCode(sparePart.getCode());
            sp.setName(sparePart.getName());
            sp.setSpecification(sparePart.getSpecification());
            sp.setUnit(sparePart.getUnit());
            sp.setSafetyStock(sparePart.getSafetyStock());
            sp.setMaxStock(sparePart.getMaxStock());
            sp.setSubstituteIds(sparePart.getSubstituteIds());
            return repository.saveSparePart(sp);
        }
        throw new RuntimeException("备件不存在: " + id);
    }

    public void deleteSparePart(String id) {
        repository.deleteSparePart(id);
    }

    public SparePart stockIn(String id, int quantity) {
        Optional<SparePart> existing = repository.findSparePartById(id);
        if (existing.isPresent()) {
            SparePart sp = existing.get();
            int newQuantity = sp.getQuantity() + quantity;
            if (newQuantity > sp.getMaxStock()) {
                throw new RuntimeException("入库数量超过最大库存限制");
            }
            sp.setQuantity(newQuantity);
            repository.saveSparePart(sp);
            workOrderService.autoFulfillWaitingOrders();
            return sp;
        }
        throw new RuntimeException("备件不存在: " + id);
    }

    public boolean reserveSparePart(String sparePartId, int quantity) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(sparePartId);
        if (!sparePartOpt.isPresent()) {
            return false;
        }

        SparePart sparePart = sparePartOpt.get();
        if (sparePart.getAvailableQuantity() >= quantity) {
            sparePart.setReservedQuantity(sparePart.getReservedQuantity() + quantity);
            repository.saveSparePart(sparePart);
            return true;
        }
        return false;
    }

    public void releaseReservation(String sparePartId, int quantity) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(sparePartId);
        if (sparePartOpt.isPresent()) {
            SparePart sparePart = sparePartOpt.get();
            int newReserved = Math.max(0, sparePart.getReservedQuantity() - quantity);
            sparePart.setReservedQuantity(newReserved);
            repository.saveSparePart(sparePart);
        }
    }

    public void consumeSparePart(String sparePartId, int quantity) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(sparePartId);
        if (sparePartOpt.isPresent()) {
            SparePart sparePart = sparePartOpt.get();
            sparePart.setQuantity(sparePart.getQuantity() - quantity);
            sparePart.setReservedQuantity(Math.max(0, sparePart.getReservedQuantity() - quantity));
            repository.saveSparePart(sparePart);
        }
    }

    public List<SparePart> getSubstitutes(String sparePartId) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(sparePartId);
        if (!sparePartOpt.isPresent()) {
            return new ArrayList<>();
        }

        List<SparePart> substitutes = new ArrayList<>();
        for (String subId : sparePartOpt.get().getSubstituteIds()) {
            repository.findSparePartById(subId).ifPresent(substitutes::add);
        }
        return substitutes;
    }

    public List<SparePart> findAvailableSubstitutes(String sparePartId, int quantity) {
        List<SparePart> substitutes = getSubstitutes(sparePartId);
        return substitutes.stream()
                .filter(sp -> sp.getAvailableQuantity() >= quantity)
                .collect(Collectors.toList());
    }

    public void triggerPurchaseIfNeeded(String sparePartId, int quantity) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(sparePartId);
        if (!sparePartOpt.isPresent()) {
            return;
        }

        SparePart sparePart = sparePartOpt.get();
        int available = sparePart.getAvailableQuantity();

        if (available < quantity) {
            int toPurchase = Math.max(sparePart.getSafetyStock() * 2, quantity - available);
            purchaseOrderService.createPurchaseOrder(sparePartId, toPurchase);
        }
    }

    public List<SparePart> getLowStockSpareParts() {
        return repository.findAllSpareParts().stream()
                .filter(SparePart::isLowStock)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getSparePartWithDetails(String id) {
        Optional<SparePart> sparePartOpt = repository.findSparePartById(id);
        if (!sparePartOpt.isPresent()) {
            throw new RuntimeException("备件不存在: " + id);
        }

        SparePart sparePart = sparePartOpt.get();
        List<SparePart> substitutes = getSubstitutes(id);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("sparePart", sparePart);
        result.put("substitutes", substitutes);
        result.put("availableQuantity", sparePart.getAvailableQuantity());
        result.put("isLowStock", sparePart.isLowStock());
        result.put("isOverStock", sparePart.isOverStock());

        return result;
    }
}
