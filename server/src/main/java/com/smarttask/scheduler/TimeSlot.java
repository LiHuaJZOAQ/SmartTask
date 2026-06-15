package com.smarttask.scheduler;

import java.time.LocalDate;
import java.time.LocalTime;

public class TimeSlot {
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int durationMinutes;
    
    public TimeSlot(LocalDate date, LocalTime startTime, LocalTime endTime) {
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = (int) java.time.Duration.between(startTime, endTime).toMinutes();
    }
    
    public LocalDate getDate() {
        return date;
    }
    
    public LocalTime getStartTime() {
        return startTime;
    }
    
    public LocalTime getEndTime() {
        return endTime;
    }
    
    public int getDurationMinutes() {
        return durationMinutes;
    }
    
    public int getRemainingDuration(int neededDuration) {
        return Math.min(neededDuration, durationMinutes);
    }
    
    public TimeSlot split(int durationMinutes) {
        LocalTime newEndTime = startTime.plusMinutes(durationMinutes);
        return new TimeSlot(date, startTime, newEndTime);
    }
    
    @Override
    public String toString() {
        return String.format("TimeSlot(%s %s-%s, %d min)", 
                date, startTime, endTime, durationMinutes);
    }
}