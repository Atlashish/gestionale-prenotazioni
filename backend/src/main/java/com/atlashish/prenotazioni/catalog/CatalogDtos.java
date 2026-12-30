package com.atlashish.prenotazioni.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record ServiceView(Long id, String name, String description, int durationMinutes, int priceCents,
                              boolean active) {
        static ServiceView of(ServiceOffering s) {
            return new ServiceView(s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes(),
                    s.getPriceCents(), s.isActive());
        }
    }

    public record ServiceRequest(
            @NotBlank(message = "Scrivi il nome del servizio") @Size(max = 80) String name,
            @Size(max = 300, message = "Massimo 300 caratteri") String description,
            @Min(value = 5, message = "Almeno 5 minuti") @Max(value = 480, message = "Al massimo 8 ore") int durationMinutes,
            @Min(value = 0, message = "Il prezzo non può essere negativo") int priceCents,
            boolean active) {
    }

    /** What customers see: no working hours, no inactive people. */
    public record PublicStaffView(Long id, String name, String jobTitle, List<Long> serviceIds) {
        static PublicStaffView of(StaffMember s) {
            return new PublicStaffView(s.getId(), s.getName(), s.getJobTitle(), idsOfServices(s));
        }
    }

    public record ShiftDto(
            @Min(1) @Max(7) int dayOfWeek,
            @NotNull(message = "Indica l'ora di inizio") LocalTime start,
            @NotNull(message = "Indica l'ora di fine") LocalTime end) {
    }

    public record StaffView(Long id, String name, String jobTitle, String color, boolean active,
                            List<Long> serviceIds, List<ShiftDto> shifts) {
        static StaffView of(StaffMember s) {
            List<ShiftDto> shifts = s.getWorkingHours().stream()
                    .map(h -> new ShiftDto(h.getDay().getValue(), h.getStartTime(), h.getEndTime()))
                    .sorted(Comparator.comparing(ShiftDto::dayOfWeek).thenComparing(ShiftDto::start))
                    .toList();
            return new StaffView(s.getId(), s.getName(), s.getJobTitle(), s.getColor(), s.isActive(),
                    idsOfServices(s), shifts);
        }
    }

    public record StaffRequest(
            @NotBlank(message = "Scrivi il nome") @Size(max = 80) String name,
            @Size(max = 80) String jobTitle,
            @NotNull @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "Colore non valido") String color,
            boolean active,
            @NotNull List<Long> serviceIds,
            @NotNull @Valid List<ShiftDto> shifts) {
    }

    public record TimeOffView(Long id, Long staffId, String staffName, LocalDateTime startsAt, LocalDateTime endsAt,
                              String reason) {
        static TimeOffView of(TimeOff t) {
            StaffMember s = t.getStaff();
            return new TimeOffView(t.getId(), s == null ? null : s.getId(), s == null ? null : s.getName(),
                    t.getStartsAt(), t.getEndsAt(), t.getReason());
        }
    }

    public record TimeOffRequest(
            Long staffId,
            @NotNull(message = "Indica l'inizio") LocalDateTime startsAt,
            @NotNull(message = "Indica la fine") LocalDateTime endsAt,
            @Size(max = 120, message = "Massimo 120 caratteri") String reason) {
    }

    private static List<Long> idsOfServices(StaffMember s) {
        return s.getServices().stream().map(ServiceOffering::getId).sorted().toList();
    }
}
