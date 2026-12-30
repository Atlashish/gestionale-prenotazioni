package com.atlashish.prenotazioni.catalog;

import com.atlashish.prenotazioni.catalog.CatalogDtos.PublicStaffView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.ServiceRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.ServiceView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.ShiftDto;
import com.atlashish.prenotazioni.catalog.CatalogDtos.StaffRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.StaffView;
import com.atlashish.prenotazioni.catalog.CatalogDtos.TimeOffRequest;
import com.atlashish.prenotazioni.catalog.CatalogDtos.TimeOffView;
import com.atlashish.prenotazioni.config.ApiException;
import com.atlashish.prenotazioni.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class CatalogService {

    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final TimeOffRepository timeOff;

    CatalogService(ServiceOfferingRepository services, StaffMemberRepository staff, TimeOffRepository timeOff) {
        this.services = services;
        this.staff = staff;
        this.timeOff = timeOff;
    }

    @Transactional(readOnly = true)
    public List<ServiceView> activeServices() {
        return services.findByActiveTrueOrderByPriceCentsAscNameAsc().stream().map(ServiceView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<PublicStaffView> activeStaff() {
        return staff.findByActiveTrueOrderByName().stream().map(PublicStaffView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceView> allServices() {
        return services.findAllByOrderByActiveDescNameAsc().stream().map(ServiceView::of).toList();
    }

    public ServiceView createService(ServiceRequest r) {
        ServiceOffering service = new ServiceOffering(r.name(), r.description(), r.durationMinutes(), r.priceCents());
        service.update(r.name(), r.description(), r.durationMinutes(), r.priceCents(), r.active());
        return ServiceView.of(services.save(service));
    }

    public ServiceView updateService(Long id, ServiceRequest r) {
        ServiceOffering service = services.findById(id)
                .orElseThrow(() -> ApiException.notFound("Servizio non trovato."));
        service.update(r.name(), r.description(), r.durationMinutes(), r.priceCents(), r.active());
        return ServiceView.of(service);
    }

    @Transactional(readOnly = true)
    public List<StaffView> allStaff() {
        return staff.findAllByOrderByActiveDescNameAsc().stream().map(StaffView::of).toList();
    }

    public StaffView createStaff(StaffRequest request) {
        return saveStaff(new StaffMember(), request);
    }

    public StaffView updateStaff(Long id, StaffRequest request) {
        return saveStaff(findStaff(id), request);
    }

    private StaffView saveStaff(StaffMember member, StaffRequest r) {
        requireValidShifts(r.shifts());
        List<WorkingHours> hours = r.shifts().stream()
                .map(s -> new WorkingHours(DayOfWeek.of(s.dayOfWeek()), s.start(), s.end()))
                .toList();
        member.update(r.name(), r.jobTitle(), r.color(), r.active(), services.findAllById(r.serviceIds()), hours);
        return StaffView.of(staff.save(member));
    }

    private static void requireValidShifts(List<ShiftDto> shifts) {
        List<ShiftDto> sorted = shifts.stream()
                .sorted(Comparator.comparing(ShiftDto::dayOfWeek).thenComparing(ShiftDto::start))
                .toList();
        ShiftDto previous = null;
        for (ShiftDto shift : sorted) {
            if (!shift.start().isBefore(shift.end())) {
                throw ApiException.rejected("Ogni turno deve finire dopo l'ora di inizio.");
            }
            if (previous != null && previous.dayOfWeek() == shift.dayOfWeek()
                    && shift.start().isBefore(previous.end())) {
                throw ApiException.rejected("Due turni dello stesso giorno si sovrappongono.");
            }
            previous = shift;
        }
    }

    /** Staff see closures and their own absences: why a colleague is away is not their business. */
    @Transactional(readOnly = true)
    public List<TimeOffView> timeOff(LocalDateTime from, LocalDateTime to, CurrentUser user) {
        return timeOff.findOverlapping(from, to).stream()
                .filter(t -> t.getStaff() == null || user.canSee(t.getStaff().getId()))
                .map(TimeOffView::of).toList();
    }

    public TimeOffView addTimeOff(TimeOffRequest r) {
        if (!r.startsAt().isBefore(r.endsAt())) {
            throw ApiException.rejected("La fine deve essere dopo l'inizio.");
        }
        StaffMember member = r.staffId() == null ? null : findStaff(r.staffId());
        return TimeOffView.of(timeOff.save(new TimeOff(member, r.startsAt(), r.endsAt(), r.reason())));
    }

    public void removeTimeOff(Long id) {
        timeOff.deleteById(id);
    }

    private StaffMember findStaff(Long id) {
        return staff.findById(id).orElseThrow(() -> ApiException.notFound("Collaboratore non trovato."));
    }
}
