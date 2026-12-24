package com.volunteer.model;

import java.time.LocalDateTime;

/** 志愿活动信息。 */
public class Activity {
    private int activityId;
    private String theme;
    private LocalDateTime startTime;
    private String location;
    private int requiredPeople;
    private int registeredCount;

    public Activity() {
    }

    public int getActivityId() {
        return activityId;
    }

    public void setActivityId(int activityId) {
        this.activityId = activityId;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getRequiredPeople() {
        return requiredPeople;
    }

    public void setRequiredPeople(int requiredPeople) {
        this.requiredPeople = requiredPeople;
    }

    public int getRegisteredCount() {
        return registeredCount;
    }

    public void setRegisteredCount(int registeredCount) {
        this.registeredCount = registeredCount;
    }

    public int getRemainingSlots() {
        return Math.max(0, requiredPeople - registeredCount);
    }

    public boolean isFull() {
        return registeredCount >= requiredPeople;
    }

    @Override
    public String toString() {
        return theme + "（" + (startTime == null ? "" : startTime.toLocalDate()) + "）";
    }
}
