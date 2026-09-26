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
                "mailhog", 1025, "", "", "", false, DEV, false, "http://localhost:4200"))
                .doesNotThrowAnyException();
    }

    @Test
    void localHostInProdWithoutInterlock_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "mailhog", 1025, "", "", "", false, PROD, false, "http://localhost:4200"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ALLOW_LOCAL_SMTP");
    }

    @Test
    void localHostInProdWithInterlock_starts() {
        assertThatCode(() -> SmtpConfigValidator.validate(
                "mailhog", 1025, "", "", "", false, PROD, true, "http://localhost:4200"))
                .doesNotThrowAnyException();
    }

    @Test
    void unsetHostInProd_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "  ", 1025, "", "", "", false, PROD, false, "https://app.example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ALLOW_LOCAL_SMTP");
    }

    @Test
    void externalHostWithoutCredentials_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "", "", "noreply@example.com", true, PROD, false, "https://app.example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_USERNAME/SMTP_PASSWORD");
    }

    @Test
    void externalHostWithoutFrom_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "relay@example.com", "secret", "", true, PROD, false, "https://app.example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_FROM");
    }

    @Test
    void externalHostWithoutAuth_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "relay@example.com", "secret", "relay@example.com", false, PROD, false, "https://app.example.com"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SMTP_AUTH");
    }

    @Test
    void externalHostWithLoopbackFrontendUrlInProd_failsFast() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "relay@example.com", "secret", "relay@example.com", true, PROD, false, "http://localhost:4200"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FRONTEND_URL");
    }

    @Test
    void externalHostWithLoopbackFrontendUrlFailsEvenWithInterlock() {
        assertThatThrownBy(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "relay@example.com", "secret", "relay@example.com", true, PROD, true, "http://127.0.0.1:4200"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FRONTEND_URL");
    }

    @Test
    void fullyConfiguredExternalHostStarts() {
        assertThatCode(() -> SmtpConfigValidator.validate(
                "smtp.example.com", 587, "relay@example.com", "secret", "relay@example.com", true, PROD, false, "https://app.example.com"))
                .doesNotThrowAnyException();
    }
}
