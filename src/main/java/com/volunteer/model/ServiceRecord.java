package com.volunteer.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 志愿服务记录（含志愿者、活动展示字段）。 */
public class ServiceRecord {
    private int recordId;
    private int activityId;
    private int volunteerId;
    private String volunteerNo;
    private String volunteerName;
    private String activityTheme;
    private BigDecimal serviceHours;
    private String performanceEvaluation;
    private LocalDateTime recordedAt;

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
    }

    public int getActivityId() {
        return activityId;
    }

    public void setActivityId(int activityId) {
        this.activityId = activityId;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public String getVolunteerNo() {
        return volunteerNo;
    }

    public void setVolunteerNo(String volunteerNo) {
        this.volunteerNo = volunteerNo;
    }

    public String getVolunteerName() {
        return volunteerName;
    }

    public void setVolunteerName(String volunteerName) {
        this.volunteerName = volunteerName;
    }

    public String getActivityTheme() {
        return activityTheme;
    }

    public void setActivityTheme(String activityTheme) {
        this.activityTheme = activityTheme;
    }

    public BigDecimal getServiceHours() {
        return serviceHours;
    }

    public void setServiceHours(BigDecimal serviceHours) {
        this.serviceHours = serviceHours;
    }

    public String getPerformanceEvaluation() {
        return performanceEvaluation;
    }

    public void setPerformanceEvaluation(String performanceEvaluation) {
        this.performanceEvaluation = performanceEvaluation;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
