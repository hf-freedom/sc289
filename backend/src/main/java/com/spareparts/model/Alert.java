package com.spareparts.model;

import java.time.LocalDateTime;

public class Alert {
    private String id;
    private AlertType type;
    private String message;
    private String relatedId;
    private LocalDateTime createTime;
    private boolean resolved;

    public enum AlertType {
        LOW_STOCK,
        OVER_STOCK,
        BACKLOG,
        PURCHASE_TIMEOUT,
        WORK_ORDER_PREEMPTED
    }

    public Alert() {
        this.createTime = LocalDateTime.now();
        this.resolved = false;
    }

    public Alert(AlertType type, String message, String relatedId) {
        this();
        this.type = type;
        this.message = message;
        this.relatedId = relatedId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public AlertType getType() {
        return type;
    }

    public void setType(AlertType type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(String relatedId) {
        this.relatedId = relatedId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }
}
