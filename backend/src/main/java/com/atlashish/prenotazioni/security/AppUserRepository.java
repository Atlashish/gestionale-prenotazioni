package com.atlashish.prenotazioni.security;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = "staff")
    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findByStaffId(Long staffId);

    List<AppUser> findByStaffNotNull();
}
