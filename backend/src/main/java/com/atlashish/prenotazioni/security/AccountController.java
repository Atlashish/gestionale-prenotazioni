package com.atlashish.prenotazioni.security;

import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.catalog.StaffMemberRepository;
import com.atlashish.prenotazioni.config.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class AccountController {

    record Me(String email, AppUser.Role role, Long staffId) {
    }

    record StaffAccount(Long staffId, String email) {
    }

    record AccountRequest(
            @NotBlank(message = "Scrivi l'email") @Email(message = "Email non valida") @Size(max = 160) String email,
            @NotNull @Size(min = 8, max = 72, message = "Almeno 8 caratteri") String password) {
    }

    private final AppUserRepository users;
    private final StaffMemberRepository staff;
    private final PasswordEncoder encoder;

    AccountController(AppUserRepository users, StaffMemberRepository staff, PasswordEncoder encoder) {
        this.users = users;
        this.staff = staff;
        this.encoder = encoder;
    }

    @GetMapping("/api/auth/me")
    ResponseEntity<Me> me(@AuthenticationPrincipal CurrentUser user) {
        return user == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(new Me(user.email(), user.role(), user.staffId()));
    }

    @GetMapping("/api/admin/accounts")
    @Transactional(readOnly = true)
    List<StaffAccount> accounts() {
        return users.findByStaffNotNull().stream()
                .map(u -> new StaffAccount(u.getStaff().getId(), u.getEmail())).toList();
    }

    /** Creates the staff member's sign-in, or replaces its email and password. */
    @PutMapping("/api/admin/staff/{staffId}/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void setAccount(@PathVariable Long staffId, @Valid @RequestBody AccountRequest request) {
        StaffMember member = staff.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("Collaboratore non trovato."));
        users.findByEmail(request.email().strip().toLowerCase())
                .filter(u -> u.getStaff() == null || !u.getStaff().getId().equals(staffId))
                .ifPresent(u -> {
                    throw ApiException.conflict("Questa email è già usata da un altro accesso.");
                });
        String hash = encoder.encode(request.password());
        users.findByStaffId(staffId).ifPresentOrElse(
                u -> u.setCredentials(request.email(), hash),
                () -> users.save(AppUser.staff(request.email(), hash, member)));
    }
}
