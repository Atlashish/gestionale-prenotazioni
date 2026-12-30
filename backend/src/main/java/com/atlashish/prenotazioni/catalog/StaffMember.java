package com.atlashish.prenotazioni.catalog;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Entity
public class StaffMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String jobTitle;
    private String color;
    private boolean active = true;

    @ManyToMany
    @JoinTable(name = "staff_service",
            joinColumns = @JoinColumn(name = "staff_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id"))
    private Set<ServiceOffering> services = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "staff_id", nullable = false, updatable = false)
    private Set<WorkingHours> workingHours = new HashSet<>();

    public StaffMember() {
    }

    public void update(String name, String jobTitle, String color, boolean active,
                       Collection<ServiceOffering> services, Collection<WorkingHours> hours) {
        this.name = name;
        this.jobTitle = jobTitle == null ? "" : jobTitle;
        this.color = color;
        this.active = active;
        this.services.clear();
        this.services.addAll(services);
        this.workingHours.clear();
        this.workingHours.addAll(hours);
    }

    public boolean offers(Long serviceId) {
        return services.stream().anyMatch(s -> s.getId().equals(serviceId));
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getJobTitle() { return jobTitle; }
    public String getColor() { return color; }
    public boolean isActive() { return active; }
    public Set<ServiceOffering> getServices() { return services; }
    public Set<WorkingHours> getWorkingHours() { return workingHours; }
}
