package com.atlashish.prenotazioni.security;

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

@Entity
public class AppUser {

    public enum Role { ADMIN, STAFF }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_id")
    private StaffMember staff;

    protected AppUser() {
    }

    public static AppUser admin(String email, String passwordHash) {
        return new AppUser(email, passwordHash, Role.ADMIN, null);
    }

    public static AppUser staff(String email, String passwordHash, StaffMember staff) {
        return new AppUser(email, passwordHash, Role.STAFF, staff);
    }

    private AppUser(String email, String passwordHash, Role role, StaffMember staff) {
        this.role = role;
        this.staff = staff;
        setCredentials(email, passwordHash);
    }

    public void setCredentials(String email, String passwordHash) {
        this.email = email.strip().toLowerCase();
        this.passwordHash = passwordHash;
    }

    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public StaffMember getStaff() { return staff; }
}
