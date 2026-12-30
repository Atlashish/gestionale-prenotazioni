package com.atlashish.prenotazioni.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

@Validated
@ConfigurationProperties("salon")
public record SalonProperties(
        @NotBlank String name,
        String tagline,
        String address,
        String phone,
        @NotNull ZoneId timeZone,
        @NotBlank String publicUrl,
        @NotBlank String mailFrom,
        @Min(5) int slotMinutes,
        @Min(0) int minNoticeHours,
        @Min(1) int maxDaysAhead,
        @Min(0) int cancelNoticeHours,
        @Min(1) int reminderHours,
        @Min(1) int maxDailyBookingsPerEmail,
        boolean logEmails,
        String adminEmail,
        String adminPassword) {
}
