package com.atlashish.prenotazioni.booking;

import com.atlashish.prenotazioni.catalog.ServiceOffering;
import com.atlashish.prenotazioni.catalog.StaffMember;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Unguessable id used in the link sent to the customer. */
    private UUID token = UUID.randomUUID();
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private ServiceOffering service;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private StaffMember staff;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    /** Copied from the service, so later price changes do not rewrite history. */
    private int priceCents;
    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.CONFIRMED;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime reminderSentAt;

    protected Booking() {
    }

    public Booking(ServiceOffering service, StaffMember staff, LocalDateTime startsAt, Customer customer,
                   LocalDateTime createdAt) {
        this.service = service;
        this.priceCents = service.getPriceCents();
        this.customerName = customer.name().strip();
        this.customerEmail = customer.email() == null || customer.email().isBlank() ? null : customer.email().strip();
        this.customerPhone = customer.phone().strip();
        this.notes = customer.notes() == null ? "" : customer.notes().strip();
        this.createdAt = createdAt;
        this.staff = staff;
        this.startsAt = startsAt;
        this.endsAt = startsAt.plusMinutes(service.getDurationMinutes());
    }

    /** Moves the appointment keeping the length it was booked with. */
    public void moveTo(StaffMember staff, LocalDateTime startsAt) {
        this.endsAt = startsAt.plus(Duration.between(this.startsAt, this.endsAt));
        this.startsAt = startsAt;
        this.staff = staff;
        this.reminderSentAt = null;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public void markReminded(LocalDateTime when) {
        this.reminderSentAt = when;
    }

    public Long getId() { return id; }
    public UUID getToken() { return token; }
    public ServiceOffering getService() { return service; }
    public StaffMember getStaff() { return staff; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public LocalDateTime getEndsAt() { return endsAt; }
    public int getPriceCents() { return priceCents; }
    public BookingStatus getStatus() { return status; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public String getNotes() { return notes; }
}
