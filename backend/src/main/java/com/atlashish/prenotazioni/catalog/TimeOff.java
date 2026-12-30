package com.atlashish.prenotazioni.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

/** Holidays, sick days, closures. Without a staff member it closes the whole salon. */
@Entity
public class TimeOff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private StaffMember staff;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String reason;

    protected TimeOff() {
    }

    public TimeOff(StaffMember staff, LocalDateTime startsAt, LocalDateTime endsAt, String reason) {
        this.staff = staff;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason == null ? "" : reason;
    }

    public boolean appliesTo(Long staffId) {
        return staff == null || staff.getId().equals(staffId);
    }

    public Long getId() { return id; }
    public StaffMember getStaff() { return staff; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public LocalDateTime getEndsAt() { return endsAt; }
    public String getReason() { return reason; }
}
