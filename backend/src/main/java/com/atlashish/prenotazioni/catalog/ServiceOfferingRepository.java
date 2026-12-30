package com.atlashish.prenotazioni.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {

    List<ServiceOffering> findAllByOrderByActiveDescNameAsc();

    List<ServiceOffering> findByActiveTrueOrderByPriceCentsAscNameAsc();
}
