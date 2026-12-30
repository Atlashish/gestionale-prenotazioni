package com.atlashish.prenotazioni.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Signs out sessions opened before the account changed: a new password or email, or a staff
 * member who no longer works here, takes effect at the next request rather than at expiry.
 */
class StaleSessionFilter extends OncePerRequestFilter {

    private final AppUserRepository users;

    StaleSessionFilter(AppUserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CurrentUser signedIn) {
            boolean unchanged = users.findByEmail(signedIn.email()).map(CurrentUser::of)
                    .filter(CurrentUser::isEnabled).filter(signedIn::equals).isPresent();
            if (!unchanged) {
                new SecurityContextLogoutHandler().logout(request, response, authentication);
            }
        }
        chain.doFilter(request, response);
    }
}
