package com.ticks.auth.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailsTest {

    @Test
    void normalize_lowercasesAndTrims() {
        assertThat(Emails.normalize("  Profa@Gmail.COM ")).isEqualTo("profa@gmail.com");
    }

    @Test
    void normalize_nullSafe() {
        assertThat(Emails.normalize(null)).isNull();
    }

    @Test
    void same_ignoresCaseAndSurroundingSpaces() {
        assertThat(Emails.same("Profa@Gmail.com", " profa@GMAIL.com ")).isTrue();
        assertThat(Emails.same("a@b.com", "c@d.com")).isFalse();
        assertThat(Emails.same(null, null)).isTrue();
        assertThat(Emails.same(null, "a@b.com")).isFalse();
    }
}
