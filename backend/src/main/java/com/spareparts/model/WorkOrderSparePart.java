package com.spareparts.model;

public class WorkOrderSparePart {
    private String sparePartId;
    private int quantity;
    private int reservedQuantity;
    private ReservationStatus status;
    private boolean preempted;

    public enum ReservationStatus {
        RESERVED, PARTIAL, WAITING, FULFILLED
    }

    public WorkOrderSparePart() {
        this.status = ReservationStatus.WAITING;
    }

    public WorkOrderSparePart(String sparePartId, int quantity) {
        this.sparePartId = sparePartId;
        this.quantity = quantity;
        this.reservedQuantity = 0;
        this.status = ReservationStatus.WAITING;
    }

    public String getSparePartId() {
        return sparePartId;
    }

    public void setSparePartId(String sparePartId) {
        this.sparePartId = sparePartId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getReservedQuantity() {
        return reservedQuantity;
    }

    public void setReservedQuantity(int reservedQuantity) {
        this.reservedQuantity = reservedQuantity;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public boolean isFullyReserved() {
        return reservedQuantity >= quantity;
    }

    public boolean isPartiallyReserved() {
        return reservedQuantity > 0 && reservedQuantity < quantity;
    }

    public boolean isPreempted() {
        return preempted;
    }

    public void setPreempted(boolean preempted) {
        this.preempted = preempted;
    }
}
