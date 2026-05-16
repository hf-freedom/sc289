package com.spareparts.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class WorkOrder {
    private String id;
    private String code;
    private String title;
    private String description;
    private Priority priority;
    private Status status;
    private List<WorkOrderSparePart> spareParts = new ArrayList<>();
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private boolean preempted = false;

    public enum Priority {
        NORMAL, URGENT
    }

    public enum Status {
        PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    }

    public WorkOrder() {
        this.priority = Priority.NORMAL;
        this.status = Status.PENDING;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
        this.updateTime = LocalDateTime.now();
    }

    public List<WorkOrderSparePart> getSpareParts() {
        return spareParts;
    }

    public void setSpareParts(List<WorkOrderSparePart> spareParts) {
        this.spareParts = spareParts;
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

    public boolean isPreempted() {
        return preempted;
    }

    public void setPreempted(boolean preempted) {
        this.preempted = preempted;
    }
}
