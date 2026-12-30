package com.atlashish.prenotazioni.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** One shift on one weekday. A lunch break is simply two shifts on the same day. */
@Entity
public class WorkingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** ISO weekday, 1 = Monday. */
    private int dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    protected WorkingHours() {
    }

    public WorkingHours(DayOfWeek day, LocalTime startTime, LocalTime endTime) {
        this.dayOfWeek = day.getValue();
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public DayOfWeek getDay() { return DayOfWeek.of(dayOfWeek); }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
}
