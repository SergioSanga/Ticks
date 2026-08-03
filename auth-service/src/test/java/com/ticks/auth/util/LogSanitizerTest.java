package com.ticks.auth.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LogSanitizerTest {

    @Test
    void sanitize_returnsNull_whenInputIsNull() {
        assertThat(LogSanitizer.sanitize(null)).isNull();
    }

    @Test
    void sanitize_returnsBlank_whenInputIsBlank() {
        assertThat(LogSanitizer.sanitize("   ")).isEqualTo("   ");
    }

    @Test
    void sanitize_redactsJwtToken() {
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";

        String result = LogSanitizer.sanitize("Login failed with token " + jwt);

        assertThat(result).isEqualTo("Login failed with token [REDACTED]");
        assertThat(result).doesNotContain(jwt);
    }

    @Test
    void sanitize_redactsSixDigitCode() {
        String result = LogSanitizer.sanitize("Your verification code is 482917");

        assertThat(result).isEqualTo("Your verification code is [REDACTED]");
    }

    @Test
    void sanitize_keepsPlainTextUnchanged() {
        String input = "User 550e8400-e29b-41d4-a716-446655440000 logged in";

        assertThat(LogSanitizer.sanitize(input)).isEqualTo(input);
    }

    @Test
    void sanitize_redactsMultipleSensitiveValues() {
        String jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";

        String result = LogSanitizer.sanitize("code=482917 token=" + jwt);

        assertThat(result).isEqualTo("code=[REDACTED] token=[REDACTED]");
    }
}
