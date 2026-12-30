package com.atlashish.prenotazioni.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** The signed-in user. Staff members see their own agenda only; the admin sees them all. */
public record CurrentUser(String email, String passwordHash, AppUser.Role role, Long staffId, boolean enabled)
        implements UserDetails {

    static CurrentUser of(AppUser user) {
        var staff = user.getStaff();
        return new CurrentUser(user.getEmail(), user.getPasswordHash(), user.getRole(),
                staff == null ? null : staff.getId(), staff == null || staff.isActive());
    }

    public boolean canSee(Long agendaStaffId) {
        return role == AppUser.Role.ADMIN || agendaStaffId.equals(staffId);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
