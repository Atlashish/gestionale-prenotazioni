package com.atlashish.prenotazioni;

import com.atlashish.prenotazioni.catalog.StaffMember;
import com.atlashish.prenotazioni.notification.ReminderJob;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AgendaTest extends IntegrationTest {

    @Autowired private ReminderJob reminders;

    @Test
    void simultaneousBookingsOnTheSameSlotLeaveOnlyOne() throws Exception {
        int attempts = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        var pool = Executors.newFixedThreadPool(attempts);
        try {
            for (int i = 0; i < attempts; i++) {
                Callable<Integer> attempt = () -> {
                    start.await();
                    return mvc.perform(json(post("/api/admin/bookings"), deskBooking(anna, "2026-03-05T10:00"))
                            .with(as(ADMIN))).andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(attempt));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (var result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsOnly(201, 409).containsOnlyOnce(201);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject("select count(*) from booking", Long.class)).isEqualTo(1);
    }

    @Test
    void anonymousVisitorsAreKeptOut() throws Exception {
        mvc.perform(agenda()).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/admin/bookings"), deskBooking(anna, "2026-03-05T10:00")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signInWorksWithTheRightPasswordOnly() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).param("username", ADMIN).param("password", "wrong"))
                .andExpect(status().isUnauthorized());
        var session = mvc.perform(post("/api/auth/login").with(csrf()).param("username", "Admin@Test.it")
                .param("password", PASSWORD)).andExpect(status().isNoContent()).andReturn().getRequest().getSession();
        mvc.perform(get("/api/auth/me").session((MockHttpSession) session))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void writesWithoutCsrfTokenAreRefused() throws Exception {
        mvc.perform(post("/api/admin/bookings").with(as(ADMIN)).contentType("application/json")
                .content(deskBooking(anna, "2026-03-05T10:00"))).andExpect(status().isForbidden());
    }

    @Test
    void staffSeeAndManageOnlyTheirOwnAgenda() throws Exception {
        book("2026-03-05T10:00", anna);
        long brunosBooking = book("2026-03-05T10:00", bruno);

        mvc.perform(agenda().with(as(ADMIN))).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(agenda().with(as(ANNA_LOGIN))).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].staffName").value("Anna"));
        mvc.perform(json(put("/api/admin/bookings/{id}/status", brunosBooking), "{\"status\": \"CANCELLED\"}")
                .with(as(ANNA_LOGIN))).andExpect(status().isNotFound());
        mvc.perform(json(post("/api/admin/bookings"), deskBooking(bruno, "2026-03-05T12:00")).with(as(ANNA_LOGIN)))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(get("/api/admin/stats").param("from", "2026-03-01").param("to", "2026-03-31")
                .with(as(ANNA_LOGIN))).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/admin/services"), "{}").with(as(ANNA_LOGIN))).andExpect(status().isForbidden());
    }

    @Test
    void movingChecksForClashesAndFreesTheOldSlot() throws Exception {
        long first = book("2026-03-05T10:00", anna);
        book("2026-03-05T11:00", anna);

        mvc.perform(move(first, "2026-03-05T11:15")).andExpect(status().isConflict());
        mvc.perform(move(first, "2026-03-05T10:15")).andExpect(status().isOk())
                .andExpect(jsonPath("$.endsAt").value("2026-03-05T10:45:00"));
    }

    @Test
    void revenueCountsCompletedAppointmentsOnly() throws Exception {
        long done = book("2026-03-03T09:00", anna);
        long missed = book("2026-03-03T09:30", anna);
        long future = book("2026-03-05T09:00", anna);
        setStatus(done, "COMPLETED", 200);
        setStatus(missed, "NO_SHOW", 200);
        setStatus(future, "COMPLETED", 422);

        mvc.perform(get("/api/admin/stats").param("from", "2026-03-01").param("to", "2026-03-31").with(as(ADMIN)))
                .andExpect(jsonPath("$.revenueCents").value(2000))
                .andExpect(jsonPath("$.noShows").value(1))
                .andExpect(jsonPath("$.upcoming").value(1))
                .andExpect(jsonPath("$.days", hasSize(31)));
    }

    @Test
    void remindersGoOutOnce() throws Exception {
        mvc.perform(json(post("/api/public/bookings"), onlineBooking(anna, "2026-03-05T10:00")));
        reminders.remind();
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        jdbc.update("update booking set starts_at = '2026-03-04 09:00', ends_at = '2026-03-04 09:30'");
        reminders.remind();
        reminders.remind();
        assertThat(MAIL.getReceivedMessages()).hasSize(2);
        assertThat(MAIL.getReceivedMessages()[1].getSubject()).startsWith("Promemoria");
    }

    @Test
    void staffDoNotSeeWhyAColleagueIsAway() throws Exception {
        jdbc.update("""
                insert into time_off (staff_id, starts_at, ends_at, reason) values
                (?, '2026-03-05 09:00', '2026-03-05 10:00', 'Visita medica'),
                (?, '2026-03-05 10:00', '2026-03-05 11:00', 'Corso'),
                (null, '2026-03-06 00:00', '2026-03-07 00:00', 'Chiusura')""", bruno.getId(), anna.getId());
        var request = get("/api/admin/time-off").param("from", "2026-03-01").param("to", "2026-03-31");
        mvc.perform(request.with(as(ANNA_LOGIN))).andExpect(jsonPath("$[*].reason", contains("Corso", "Chiusura")));
    }

    @Test
    void openSessionsEndWhenThePasswordChangesOrThePersonLeaves() throws Exception {
        MockHttpSession beforeChange = signIn(ANNA_LOGIN, PASSWORD);
        mvc.perform(agenda().session(beforeChange)).andExpect(status().isOk());
        mvc.perform(json(put("/api/admin/staff/{id}/account", anna.getId()),
                "{\"email\": \"anna@test.it\", \"password\": \"nuova-password\"}").with(as(ADMIN)))
                .andExpect(status().isNoContent());
        mvc.perform(agenda().session(beforeChange)).andExpect(status().isUnauthorized());

        MockHttpSession beforeLeaving = signIn(ANNA_LOGIN, "nuova-password");
        mvc.perform(agenda().session(beforeLeaving)).andExpect(status().isOk());
        jdbc.update("update staff_member set active = false where id = ?", anna.getId());
        mvc.perform(agenda().session(beforeLeaving)).andExpect(status().isUnauthorized());
    }

    private MockHttpSession signIn(String email, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf()).param("username", email)
                .param("password", password)).andExpect(status().isNoContent()).andReturn().getRequest().getSession();
    }

    @Test
    void workingHoursCanBeReplaced() throws Exception {
        String body = """
                {"name": "Anna", "jobTitle": "", "color": "#0077A3", "active": true, "serviceIds": [%d],
                 "shifts": [{"dayOfWeek": 4, "start": "15:00", "end": "16:00"}]}""".formatted(haircut.getId());
        mvc.perform(json(put("/api/admin/staff/{id}", anna.getId()), body).with(as(ADMIN)))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from working_hours where staff_id = ?", Long.class,
                anna.getId())).isEqualTo(1);
    }

    @Test
    void adminGivesStaffTheirOwnSignIn() throws Exception {
        mvc.perform(json(put("/api/admin/staff/{id}/account", bruno.getId()),
                "{\"email\": \"bruno@test.it\", \"password\": \"otto-caratteri\"}").with(as(ADMIN)))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").with(csrf()).param("username", "bruno@test.it")
                .param("password", "otto-caratteri")).andExpect(status().isNoContent());
        mvc.perform(json(put("/api/admin/staff/{id}/account", bruno.getId()),
                "{\"email\": \"anna@test.it\", \"password\": \"otto-caratteri\"}").with(as(ADMIN)))
                .andExpect(status().isConflict());
    }

    private static MockHttpServletRequestBuilder agenda() {
        return get("/api/admin/bookings").param("from", "2026-03-01").param("to", "2026-03-31");
    }

    private RequestBuilder move(long id, String startsAt) {
        return json(put("/api/admin/bookings/{id}/time", id),
                "{\"staffId\": %d, \"startsAt\": \"%s\"}".formatted(anna.getId(), startsAt)).with(as(ADMIN));
    }

    private void setStatus(long id, String value, int expected) throws Exception {
        mvc.perform(json(put("/api/admin/bookings/{id}/status", id), "{\"status\": \"%s\"}".formatted(value))
                .with(as(ADMIN))).andExpect(status().is(expected));
    }

    private long book(String startsAt, StaffMember member) throws Exception {
        String body = mvc.perform(json(post("/api/admin/bookings"), deskBooking(member, startsAt)).with(as(ADMIN)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
