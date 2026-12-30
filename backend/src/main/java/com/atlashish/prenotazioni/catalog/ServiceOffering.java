package com.atlashish.prenotazioni.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Something a customer can book: a haircut, a colour, a massage. */
@Entity
public class ServiceOffering {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    private int durationMinutes;
    private int priceCents;
    private boolean active = true;

    protected ServiceOffering() {
    }

    public ServiceOffering(String name, String description, int durationMinutes, int priceCents) {
        update(name, description, durationMinutes, priceCents, true);
    }

    public void update(String name, String description, int durationMinutes, int priceCents, boolean active) {
        this.name = name;
        this.description = description == null ? "" : description;
        this.durationMinutes = durationMinutes;
        this.priceCents = priceCents;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getDurationMinutes() { return durationMinutes; }
    public int getPriceCents() { return priceCents; }
    public boolean isActive() { return active; }
}
