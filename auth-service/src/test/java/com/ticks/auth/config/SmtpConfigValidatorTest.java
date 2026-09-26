package com.ticks.auth.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmtpConfigValidatorTest {

    private static final String[] DEV = {"dev"};
    private static final String[] PROD = {"prod"};

    @Test
    void localHostIsAllowedInDevWithoutCredentials() {
        assertThatCode(() -> SmtpConfigValidator.validate(
                "mailhog", 1025, "", "", "", false, DEV))
                .doesNotThrowAnyException();
    }

    @Test
    void localHostInProdOnlyLogs_errorNotThrown() {
        assertThatCode(() -> SmtpConfigValidator.validate(
                "mailhog", 1025, "", "", "", false, PROD))
                .doesNotThrowAnyException();
    }

    @Test
    void externalHostWithoutCredentials_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.gmail.com", 587, "", "", "noreply@ticks.app", true, PROD))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_USERNAME/SMTP_PASSWORD");
    }

    @Test
    void externalHostWithoutFrom_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.gmail.com", 587, "user@gmail.com", "secret", "", true, PROD))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_FROM");
    }

    @Test
    void externalHostWithoutAuth_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.gmail.com", 587, "user@gmail.com", "secret", "user@gmail.com", false, PROD))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_AUTH");
    }

    @Test
    void fullyConfiguredExternalHost_starts() {
        assertThatCode(() -> SmtpConfigValidator.validate(
                "smtp.gmail.com", 587, "user@gmail.com", "secret", "user@gmail.com", true, PROD))
                .doesNotThrowAnyException();
    }
}
