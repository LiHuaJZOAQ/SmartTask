package com.smarttask.dto;

import java.util.List;

public class ScheduleResultDTO {
    private List<ScheduledSubTaskDTO> scheduled;
    private List<String> unschedulableNames;
    private boolean rescheduled;
    private String notificationMessage;

    public ScheduleResultDTO() {}

    public ScheduleResultDTO(List<ScheduledSubTaskDTO> scheduled, List<String> unschedulableNames,
                             boolean rescheduled, String notificationMessage) {
        this.scheduled = scheduled;
        this.unschedulableNames = unschedulableNames;
        this.rescheduled = rescheduled;
        this.notificationMessage = notificationMessage;
    }

    public List<ScheduledSubTaskDTO> getScheduled() { return scheduled; }
    public void setScheduled(List<ScheduledSubTaskDTO> scheduled) { this.scheduled = scheduled; }
    public List<String> getUnschedulableNames() { return unschedulableNames; }
    public void setUnschedulableNames(List<String> unschedulableNames) { this.unschedulableNames = unschedulableNames; }
    public boolean isRescheduled() { return rescheduled; }
    public void setRescheduled(boolean rescheduled) { this.rescheduled = rescheduled; }
    public String getNotificationMessage() { return notificationMessage; }
    public void setNotificationMessage(String notificationMessage) { this.notificationMessage = notificationMessage; }
}
