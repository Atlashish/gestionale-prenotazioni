package com.atlashish.prenotazioni;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OnlineBookingTest extends IntegrationTest {

    @Test
    void bookingTakesTheSlotAndEmailsThePrivateLink() throws Exception {
        assertThat(freeSlots("2026-03-05")).contains("10:00:00");

        String token = read(book("2026-03-05T10:00").andExpect(status().isCreated()), "$.token");

        assertThat(freeSlots("2026-03-05")).contains("09:30:00", "10:30:00")
                .doesNotContain("09:45:00", "10:00:00", "10:15:00");
        assertThat(MAIL.getReceivedMessages()).hasSize(1);
        var message = MAIL.getReceivedMessages()[0];
        assertThat(message.getSubject()).contains("5 marzo alle 10:00");
        assertThat(message.getContent().toString()).contains("la tua prenotazione è confermata", "/prenotazione/" + token);
    }

    @Test
    void sameSlotCannotBeBookedTwice() throws Exception {
        book("2026-03-05T10:00").andExpect(status().isCreated());
        book("2026-03-05T10:15").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("non è più libero")));
    }

    @Test
    void withNoPreferenceTheLeastBusyPersonIsChosen() throws Exception {
        book("2026-03-05T09:00").andExpect(status().isCreated());
        mvc.perform(json(post("/api/public/bookings"), onlineBooking(null, "2026-03-05T11:00")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.staffName").value("Bruno"));
    }

    @Test
    void refusesTimesOutsideTheRules() throws Exception {
        book("2026-03-03T11:00").andExpect(status().isConflict()); // less than two hours from now
        book("2026-03-05T12:45").andExpect(status().isConflict()); // would end after closing
        book("2026-03-05T10:07").andExpect(status().isConflict()); // off the 15-minute grid
        book("2026-06-05T10:00").andExpect(status().isConflict()); // more than 60 days ahead
    }

    @Test
    void closuresAndHolidaysRemoveSlots() throws Exception {
        jdbc.update("insert into time_off (starts_at, ends_at, reason) values ('2026-03-05 00:00', '2026-03-05 11:00', 'x')");
        assertThat(freeSlots("2026-03-05")).startsWith("11:00:00");
        book("2026-03-05T10:00").andExpect(status().isConflict());
    }

    @Test
    void invalidDetailsAreReportedFieldByField() throws Exception {
        String body = onlineBooking(anna, "2026-03-05T10:00").replace("carla@example.com", "carla")
                .replace("true", "false");
        mvc.perform(json(post("/api/public/bookings"), body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.customerEmail").exists())
                .andExpect(jsonPath("$.fields.privacyAccepted").exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Vinci su http://truffa.example", "Vai su truffa.example", "Anna\\nHai vinto"})
    void nameCannotCarryAMessageIntoTheEmail(String name) throws Exception {
        String body = onlineBooking(anna, "2026-03-05T10:00").replace("Carla Prova", name);
        mvc.perform(json(post("/api/public/bookings"), body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.customerName").exists());
        assertThat(MAIL.getReceivedMessages()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Niccolò D'Amico", "Anna-Maria Dell’Orto", "G. Łukasz"})
    void realNamesAreAccepted(String name) throws Exception {
        String body = onlineBooking(anna, "2026-03-05T10:00").replace("Carla Prova", name);
        mvc.perform(json(post("/api/public/bookings"), body)).andExpect(status().isCreated());
    }

    @Test
    void oneAddressCannotBeFloodedByBookingAndCancelling() throws Exception {
        for (int i = 0; i < 5; i++) {
            String token = read(book("2026-03-05T10:00").andExpect(status().isCreated()), "$.token");
            mvc.perform(post("/api/public/bookings/{token}/cancel", token).with(csrf())).andExpect(status().isOk());
        }
        book("2026-03-05T10:00").andExpect(status().isUnprocessableContent());
    }

    @Test
    void cancellingFreesTheSlot() throws Exception {
        String token = read(book("2026-03-05T10:00"), "$.token");
        mvc.perform(post("/api/public/bookings/{token}/cancel", token).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        book("2026-03-05T10:00").andExpect(status().isCreated());
    }

    @Test
    void tooLateToCancelOnline() throws Exception {
        String token = read(book("2026-03-04T09:00"), "$.token"); // in 23 hours
        mvc.perform(post("/api/public/bookings/{token}/cancel", token).with(csrf()))
                .andExpect(status().isUnprocessableContent());
    }

    private ResultActions book(String startsAt) throws Exception {
        return mvc.perform(json(post("/api/public/bookings"), onlineBooking(anna, startsAt)));
    }

    private List<String> freeSlots(String date) throws Exception {
        return read(mvc.perform(get("/api/public/availability").param("serviceId", haircut.getId().toString())
                .param("staffId", anna.getId().toString()).param("from", date).param("days", "1")),
                "$[0].slots[?(@.free == true)].time");
    }

    private static <V> V read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }
}
