package com.spareparts.model;

import java.time.LocalDateTime;
import java.time.Duration;

public class PurchaseOrder {
    private String id;
    private String code;
    private String sparePartId;
    private int quantity;
    private Status status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private boolean timeout;

    public enum Status {
        PENDING, PURCHASING, ARRIVED, CANCELLED
    }

    public PurchaseOrder() {
        this.status = Status.PENDING;
        this.timeout = false;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
        this.updateTime = LocalDateTime.now();
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public boolean isTimeout() {
        if (status == Status.PENDING || status == Status.PURCHASING) {
            Duration duration = Duration.between(createTime, LocalDateTime.now());
            return duration.toHours() > 48;
        }
        return false;
    }

    public void setTimeout(boolean timeout) {
        this.timeout = timeout;
    }
}
