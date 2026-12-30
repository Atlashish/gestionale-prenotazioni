package com.atlashish.prenotazioni;

import com.atlashish.prenotazioni.catalog.ServiceOffering;
import com.atlashish.prenotazioni.catalog.ServiceOfferingRepository;
import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.catalog.StaffMemberRepository;
import com.atlashish.prenotazioni.catalog.WorkingHours;
import com.atlashish.prenotazioni.security.AppUser;
import com.atlashish.prenotazioni.security.AppUserRepository;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * The whole application on a real PostgreSQL and a local mail server.
 * It is always Tuesday 3 March 2026, 10:00 in Rome.
 */
@SpringBootTest(properties = {"spring.mail.properties.mail.smtp.auth=false",
        "spring.mail.properties.mail.smtp.starttls.enable=false"})
@AutoConfigureMockMvc
@Import({EmbeddedPostgresConfig.class, IntegrationTest.TestSetup.class})
abstract class IntegrationTest {

    protected static final String ADMIN = "admin@test.it";
    protected static final String ANNA_LOGIN = "anna@test.it";
    protected static final String PASSWORD = "test-password";

    protected static final GreenMail MAIL = new GreenMail(ServerSetupTest.SMTP.dynamicPort());

    static {
        MAIL.start();
    }

    @DynamicPropertySource
    static void mailServer(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> MAIL.getSmtp().getPort());
    }

    @TestConfiguration
    static class TestSetup {
        /** Emails go out before the request returns, so none can arrive late in the next test. */
        @Bean({"applicationTaskExecutor", "taskExecutor"})
        TaskExecutor sameThread() {
            return new SyncTaskExecutor();
        }

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-03-03T09:00:00Z"), ZoneId.of("Europe/Rome"));
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired private ServiceOfferingRepository services;
    @Autowired private StaffMemberRepository staff;
    @Autowired private AppUserRepository users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private UserDetailsService userDetails;

    protected ServiceOffering haircut;
    protected StaffMember anna;
    protected StaffMember bruno;

    @BeforeEach
    void freshSalon() throws Exception {
        jdbc.execute("truncate product, booking, time_off, app_user, working_hours, staff_service, staff_member, service_offering");
        MAIL.purgeEmailFromAllMailboxes();
        haircut = services.save(new ServiceOffering("Taglio", "", 30, 2000));
        anna = member("Anna");
        bruno = member("Bruno");
        users.save(AppUser.admin(ADMIN, encoder.encode(PASSWORD)));
        users.save(AppUser.staff(ANNA_LOGIN, encoder.encode(PASSWORD), anna));
    }

    private StaffMember member(String name) {
        StaffMember member = new StaffMember();
        member.update(name, "", "#0077A3", true, List.of(haircut), Arrays.stream(DayOfWeek.values())
                .map(day -> new WorkingHours(day, LocalTime.of(9, 0), LocalTime.of(13, 0))).toList());
        return staff.save(member);
    }

    protected RequestPostProcessor as(String email) {
        return user(userDetails.loadUserByUsername(email));
    }

    protected MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected String onlineBooking(StaffMember member, String startsAt) {
        return """
                {"serviceId": %d, "staffId": %s, "startsAt": "%s", "customerName": "Carla Prova",
                 "customerEmail": "carla@example.com", "customerPhone": "333 000 0000", "privacyAccepted": true}
                """.formatted(haircut.getId(), member == null ? "null" : member.getId(), startsAt);
    }

    protected String deskBooking(StaffMember member, String startsAt) {
        return """
                {"serviceId": %d, "staffId": %d, "startsAt": "%s", "customerName": "Dario Prova",
                 "customerPhone": "333 000 0001"}
                """.formatted(haircut.getId(), member.getId(), startsAt);
    }
}
