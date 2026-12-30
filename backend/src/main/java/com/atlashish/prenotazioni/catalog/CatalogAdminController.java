package com.atlashish.prenotazioni.catalog;

import com.atlashish.prenotazioni.catalog.CatalogDtos.ServiceRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.ServiceView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.StaffRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.StaffView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.TimeOffRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.TimeOffView;
import com.atlashish.prenotazioni.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
class CatalogAdminController {

    private final CatalogService catalog;

    CatalogAdminController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/services")
    List<ServiceView> services() {
        return catalog.allServices();
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    ServiceView createService(@Valid @RequestBody ServiceRequest request) {
        return catalog.createService(request);
    }

    @PutMapping("/services/{id}")
    ServiceView updateService(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return catalog.updateService(id, request);
    }

    @GetMapping("/staff")
    List<StaffView> staff() {
        return catalog.allStaff();
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    StaffView createStaff(@Valid @RequestBody StaffRequest request) {
        return catalog.createStaff(request);
    }

    @PutMapping("/staff/{id}")
    StaffView updateStaff(@PathVariable Long id, @Valid @RequestBody StaffRequest request) {
        return catalog.updateStaff(id, request);
    }

    @GetMapping("/time-off")
    List<TimeOffView> timeOff(@RequestParam LocalDate from, @RequestParam LocalDate to,
                              @AuthenticationPrincipal CurrentUser user) {
        return catalog.timeOff(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), user);
    }

    @PostMapping("/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    TimeOffView addTimeOff(@Valid @RequestBody TimeOffRequest request) {
        return catalog.addTimeOff(request);
    }

    @DeleteMapping("/time-off/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeTimeOff(@PathVariable Long id) {
        catalog.removeTimeOff(id);
    }
}
