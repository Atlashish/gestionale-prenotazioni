package com.atlashish.prenotazioni.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffMemberRepository extends JpaRepository<StaffMember, Long> {

    @EntityGraph(attributePaths = {"services", "workingHours"})
    List<StaffMember> findAllByOrderByActiveDescNameAsc();

    @EntityGraph(attributePaths = {"services", "workingHours"})
    List<StaffMember> findByActiveTrueOrderByName();
}
