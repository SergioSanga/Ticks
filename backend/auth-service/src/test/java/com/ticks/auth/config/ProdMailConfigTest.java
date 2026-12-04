package com.ticks.auth.config;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProdMailConfigTest {

    @SuppressWarnings("unchecked")
    @Test
    void applicationProdYamlHasNoDefaultsForCriticalSmtpValues() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/application-prod.yml")) {
            assertThat(in).isNotNull();
            Map<String, Object> yaml = new Yaml().load(in);
            Map<String, Object> spring = (Map<String, Object>) yaml.get("spring");
            Map<String, Object> mail = (Map<String, Object>) spring.get("mail");
            Map<String, Object> properties = (Map<String, Object>) mail.get("properties");
            Map<String, Object> mailProps = (Map<String, Object>) properties.get("mail");
            Map<String, Object> smtp = (Map<String, Object>) mailProps.get("smtp");
            Map<String, Object> starttls = (Map<String, Object>) smtp.get("starttls");
            Map<String, Object> application = (Map<String, Object>) yaml.get("application");
            Map<String, Object> email = (Map<String, Object>) application.get("email");
            Map<String, Object> emailVerification = (Map<String, Object>) application.get("email-verification");

            assertThat(mail.get("host")).isEqualTo("${SMTP_HOST}");
            assertThat(mail.get("port")).isEqualTo("${SMTP_PORT}");
            assertThat(mail.get("username")).isEqualTo("${SMTP_USERNAME}");
            assertThat(mail.get("password")).isEqualTo("${SMTP_PASSWORD}");
            assertThat(email.get("from")).isEqualTo("${SMTP_FROM}");
            assertThat(emailVerification.get("frontend-url")).isEqualTo("${FRONTEND_URL}");
            assertThat(smtp.get("auth")).isEqualTo("${SMTP_AUTH:true}");
            assertThat(starttls.get("enable")).isEqualTo("${SMTP_STARTTLS:true}");
            assertThat(starttls.get("required")).isEqualTo("${SMTP_STARTTLS:true}");
            assertThat(smtp.get("connectiontimeout")).isEqualTo(10000);
            assertThat(smtp.get("timeout")).isEqualTo(10000);
            assertThat(smtp.get("writetimeout")).isEqualTo(10000);
        }
    }
}
