package com.atlashish.prenotazioni.demo;

import com.atlashish.prenotazioni.booking.Booking;
import com.atlashish.prenotazioni.booking.BookingRepository;
import com.atlashish.prenotazioni.booking.BookingStatus;
import com.atlashish.prenotazioni.booking.Customer;
import com.atlashish.prenotazioni.catalog.ServiceOffering;
import com.atlashish.prenotazioni.catalog.ServiceOfferingRepository;
import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.catalog.StaffMemberRepository;
import com.atlashish.prenotazioni.catalog.TimeOff;
import com.atlashish.prenotazioni.catalog.TimeOffRepository;
import com.atlashish.prenotazioni.catalog.WorkingHours;
import com.atlashish.prenotazioni.security.AppUser;
import com.atlashish.prenotazioni.security.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Fills an empty database with an invented salon: five weeks of past bookings and two ahead. */
@Component
@Profile("demo")
@Order(2)
class DemoDataLoader implements ApplicationRunner {

    private static final String[] FIRST = {"Anna", "Marco", "Giulia", "Paolo", "Sara", "Luca", "Elena", "Davide",
            "Chiara", "Matteo", "Irene", "Simone", "Marta", "Andrea", "Silvia", "Fabio"};
    private static final String[] LAST = {"Rossi", "Russo", "Esposito", "Bianchi", "Romano", "Greco", "Conti",
            "Marino", "Gallo", "Costa", "Fontana", "Rizzo"};

    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final TimeOffRepository timeOff;
    private final BookingRepository bookings;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    /** Fixed seed: the demo looks the same at every start. */
    private final Random random = new Random(7);

    DemoDataLoader(ServiceOfferingRepository services, StaffMemberRepository staff, TimeOffRepository timeOff,
                   BookingRepository bookings, AppUserRepository users, PasswordEncoder encoder, Clock clock) {
        this.services = services;
        this.staff = staff;
        this.timeOff = timeOff;
        this.bookings = bookings;
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (services.count() > 0) {
            return;
        }
        var fringe = service("Ritocco frangia", "Due colpi di forbici tra un taglio e l'altro.", 15, 800);
        var beard = service("Barba", "Panno caldo, regolazione e rasoio sui contorni.", 30, 1500);
        var kids = service("Taglio bimbi", "Fino a 12 anni, con tutta la calma che serve.", 30, 1500);
        var shortCut = service("Taglio corto", "Shampoo, taglio e asciugatura.", 30, 2200);
        var longCut = service("Taglio e piega", "Shampoo, taglio e piega su capelli medi o lunghi.", 60, 4200);
        var colour = service("Colore", "Colore completo con piega. La prima volta fai prima una prova allergia.", 120, 7500);

        var tuesdayToSaturday = List.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY);
        var nina = member("Nina", "Colore e tagli lunghi", "#0077A3", List.of(fringe, kids, shortCut, longCut, colour),
                shifts(tuesdayToSaturday, "09:00", "13:00", "14:00", "18:00"));
        var tommaso = member("Tommaso", "Barba e tagli corti", "#8A4FA3", List.of(beard, kids, shortCut),
                shifts(tuesdayToSaturday, "10:00", "14:00", "15:00", "19:00"));
        var bea = member("Bea", "Tagli e pieghe", "#C2436B", List.of(fringe, kids, shortCut, longCut),
                shifts(List.of(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
                        "12:00", "16:00", "16:30", "20:00"));

        users.save(AppUser.staff("nina@ciuffo.test", encoder.encode("demo-nina"), nina));

        LocalDate today = LocalDate.now(clock);
        LocalDate courseDay = today.plusDays(8);
        timeOff.save(new TimeOff(tommaso, courseDay.atTime(15, 0), courseDay.atTime(19, 0), "Corso"));

        for (StaffMember member : List.of(nina, tommaso, bea)) {
            for (LocalDate day = today.minusDays(35); day.isBefore(today.plusDays(15)); day = day.plusDays(1)) {
                if (!(member == tommaso && day.equals(courseDay))) {
                    fillDay(member, day, day.isAfter(today.plusDays(3)) ? 0.35 : 0.7);
                }
            }
        }
    }

    private void fillDay(StaffMember member, LocalDate day, double fullness) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<ServiceOffering> offered = member.getServices().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId())).toList();
        for (WorkingHours shift : member.getWorkingHours().stream().filter(h -> h.getDay() == day.getDayOfWeek())
                .sorted((a, b) -> a.getStartTime().compareTo(b.getStartTime())).toList()) {
            LocalDateTime cursor = day.atTime(shift.getStartTime());
            LocalDateTime end = day.atTime(shift.getEndTime());
            while (cursor.isBefore(end)) {
                ServiceOffering service = offered.get(random.nextInt(offered.size()));
                LocalDateTime finish = cursor.plusMinutes(service.getDurationMinutes());
                if (random.nextDouble() > fullness || finish.isAfter(end)) {
                    cursor = cursor.plusMinutes(30);
                    continue;
                }
                Booking booking = new Booking(service, member, cursor, customer(), cursor.minusDays(3));
                booking.setStatus(statusFor(finish, now));
                // Invented customers never get a real reminder.
                booking.markReminded(now);
                bookings.save(booking);
                cursor = finish;
            }
        }
    }

    private BookingStatus statusFor(LocalDateTime finish, LocalDateTime now) {
        double dice = random.nextDouble();
        if (dice < 0.05) {
            return BookingStatus.CANCELLED;
        }
        if (finish.isAfter(now)) {
            return BookingStatus.CONFIRMED;
        }
        return dice < 0.10 ? BookingStatus.NO_SHOW : BookingStatus.COMPLETED;
    }

    private Customer customer() {
        String first = FIRST[random.nextInt(FIRST.length)];
        String last = LAST[random.nextInt(LAST.length)];
        return new Customer(first + " " + last, (first + "." + last).toLowerCase() + "@example.com",
                "000 000 %04d".formatted(random.nextInt(10_000)), "");
    }

    private ServiceOffering service(String name, String description, int minutes, int cents) {
        return services.save(new ServiceOffering(name, description, minutes, cents));
    }

    private StaffMember member(String name, String title, String color, List<ServiceOffering> offered,
                               List<WorkingHours> hours) {
        StaffMember member = new StaffMember();
        member.update(name, title, color, true, offered, hours);
        return staff.save(member);
    }

    private static List<WorkingHours> shifts(List<DayOfWeek> days, String... times) {
        List<WorkingHours> hours = new ArrayList<>();
        for (DayOfWeek day : days) {
            for (int i = 0; i < times.length; i += 2) {
                hours.add(new WorkingHours(day, LocalTime.parse(times[i]), LocalTime.parse(times[i + 1])));
            }
        }
        return hours;
    }
}
