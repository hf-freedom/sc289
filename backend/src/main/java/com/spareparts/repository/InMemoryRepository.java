package com.spareparts.repository;

import com.spareparts.model.*;
import org.springframework.stereotype.Repository;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
public class InMemoryRepository {

    private final Map<String, SparePart> spareParts = new ConcurrentHashMap<>();
    private final Map<String, WorkOrder> workOrders = new ConcurrentHashMap<>();
    private final Map<String, PurchaseOrder> purchaseOrders = new ConcurrentHashMap<>();
    private final List<Alert> alerts = new ArrayList<>();

    private final AtomicLong sparePartIdGenerator = new AtomicLong(1);
    private final AtomicLong workOrderIdGenerator = new AtomicLong(1);
    private final AtomicLong purchaseOrderIdGenerator = new AtomicLong(1);
    private final AtomicLong alertIdGenerator = new AtomicLong(1);

    @PostConstruct
    public void init() {
        initializeSampleData();
    }

    private void initializeSampleData() {
        SparePart part1 = new SparePart();
        part1.setId("SP001");
        part1.setCode("SP-001");
        part1.setName("电机轴承");
        part1.setSpecification("6205-2RS");
        part1.setUnit("个");
        part1.setQuantity(50);
        part1.setSafetyStock(10);
        part1.setMaxStock(200);
        part1.setReservedQuantity(0);
        spareParts.put(part1.getId(), part1);

        SparePart part2 = new SparePart();
        part2.setId("SP002");
        part2.setCode("SP-002");
        part2.setName("密封圈");
        part2.setSpecification("30x50x8");
        part2.setUnit("个");
        part2.setQuantity(8);
        part2.setSafetyStock(15);
        part2.setMaxStock(100);
        part2.setReservedQuantity(0);
        spareParts.put(part2.getId(), part2);

        SparePart part3 = new SparePart();
        part3.setId("SP003");
        part3.setCode("SP-003");
        part3.setName("液压油管");
        part3.setSpecification("DN20");
        part3.setUnit("米");
        part3.setQuantity(30);
        part3.setSafetyStock(20);
        part3.setMaxStock(150);
        part3.setReservedQuantity(0);
        spareParts.put(part3.getId(), part3);

        SparePart part4 = new SparePart();
        part4.setId("SP004");
        part4.setCode("SP-004");
        part4.setName("控制器主板");
        part4.setSpecification("PLC-200");
        part4.setUnit("块");
        part4.setQuantity(5);
        part4.setSafetyStock(3);
        part4.setMaxStock(20);
        part4.setReservedQuantity(0);
        spareParts.put(part4.getId(), part4);

        SparePart part5 = new SparePart();
        part5.setId("SP005");
        part5.setCode("SP-005");
        part5.setName("控制器备用板");
        part5.setSpecification("PLC-200-BACKUP");
        part5.setUnit("块");
        part5.setQuantity(10);
        part5.setSafetyStock(2);
        part5.setMaxStock(15);
        part5.setReservedQuantity(0);
        part5.getSubstituteIds().add("SP004");
        spareParts.put(part5.getId(), part5);

        part1.getSubstituteIds().add("SP006");
    }

    public String generateSparePartId() {
        return "SP" + String.format("%03d", sparePartIdGenerator.getAndIncrement());
    }

    public String generateWorkOrderId() {
        return "WO" + String.format("%03d", workOrderIdGenerator.getAndIncrement());
    }

    public String generatePurchaseOrderId() {
        return "PO" + String.format("%03d", purchaseOrderIdGenerator.getAndIncrement());
    }

    public String generateAlertId() {
        return "AL" + String.format("%03d", alertIdGenerator.getAndIncrement());
    }

    public List<SparePart> findAllSpareParts() {
        return new ArrayList<>(spareParts.values());
    }

    public Optional<SparePart> findSparePartById(String id) {
        return Optional.ofNullable(spareParts.get(id));
    }

    public SparePart saveSparePart(SparePart sparePart) {
        if (sparePart.getId() == null) {
            sparePart.setId(generateSparePartId());
        }
        spareParts.put(sparePart.getId(), sparePart);
        return sparePart;
    }

    public void deleteSparePart(String id) {
        spareParts.remove(id);
    }

    public List<WorkOrder> findAllWorkOrders() {
        return new ArrayList<>(workOrders.values());
    }

    public Optional<WorkOrder> findWorkOrderById(String id) {
        return Optional.ofNullable(workOrders.get(id));
    }

    public WorkOrder saveWorkOrder(WorkOrder workOrder) {
        if (workOrder.getId() == null) {
            workOrder.setId(generateWorkOrderId());
        }
        workOrders.put(workOrder.getId(), workOrder);
        return workOrder;
    }

    public void deleteWorkOrder(String id) {
        workOrders.remove(id);
    }

    public List<WorkOrder> findWaitingWorkOrders() {
        return workOrders.values().stream()
                .filter(wo -> wo.getStatus() == WorkOrder.Status.PENDING)
                .filter(wo -> wo.getSpareParts().stream()
                        .anyMatch(sp -> sp.getStatus() == WorkOrderSparePart.ReservationStatus.WAITING ||
                                       sp.getStatus() == WorkOrderSparePart.ReservationStatus.PARTIAL))
                .collect(Collectors.toList());
    }

    public List<PurchaseOrder> findAllPurchaseOrders() {
        return new ArrayList<>(purchaseOrders.values());
    }

    public Optional<PurchaseOrder> findPurchaseOrderById(String id) {
        return Optional.ofNullable(purchaseOrders.get(id));
    }

    public PurchaseOrder savePurchaseOrder(PurchaseOrder purchaseOrder) {
        if (purchaseOrder.getId() == null) {
            purchaseOrder.setId(generatePurchaseOrderId());
        }
        purchaseOrders.put(purchaseOrder.getId(), purchaseOrder);
        return purchaseOrder;
    }

    public void deletePurchaseOrder(String id) {
        purchaseOrders.remove(id);
    }

    public List<PurchaseOrder> findPendingPurchaseOrders() {
        return purchaseOrders.values().stream()
                .filter(po -> po.getStatus() == PurchaseOrder.Status.PENDING ||
                             po.getStatus() == PurchaseOrder.Status.PURCHASING)
                .collect(Collectors.toList());
    }

    public List<Alert> findAllAlerts() {
        return new ArrayList<>(alerts);
    }

    public List<Alert> findUnresolvedAlerts() {
        return alerts.stream()
                .filter(a -> !a.isResolved())
                .collect(Collectors.toList());
    }

    public Alert saveAlert(Alert alert) {
        if (alert.getId() == null) {
            alert.setId(generateAlertId());
        }
        alerts.add(alert);
        return alert;
    }

    public void clearResolvedAlerts() {
        alerts.removeIf(Alert::isResolved);
    }
}
