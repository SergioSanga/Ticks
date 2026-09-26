package com.ticks.auth.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Fails fast when outbound SMTP is misconfigured so a deployment never
 * starts with emails silently swallowed by the local MailHog capture box.
 */
@Component
public class SmtpConfigValidator implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(SmtpConfigValidator.class);

    static final Set<String> LOCAL_SMTP_HOSTS = Set.of("mailhog", "localhost", "127.0.0.1", "::1", "0.0.0.0");

    private final MailProperties mailProperties;
    private final Environment environment;
    private final String from;
    private final boolean smtpAuth;

    public SmtpConfigValidator(
            MailProperties mailProperties,
            Environment environment,
            @Value("${SMTP_FROM:${application.email.from:}}") String from,
            @Value("${spring.mail.properties.mail.smtp.auth:false}") boolean smtpAuth
    ) {
        this.mailProperties = mailProperties;
        this.environment = environment;
        this.from = from;
        this.smtpAuth = smtpAuth;
    }

    @Override
    public void afterPropertiesSet() {
        validate(mailProperties.getHost(), mailProperties.getPort(), mailProperties.getUsername(),
                mailProperties.getPassword(), from, smtpAuth, environment.getActiveProfiles());
    }

    static void validate(String host, Integer port, String username, String password, String from,
                         boolean smtpAuth, String[] activeProfiles) {
        String resolvedHost = host == null ? "" : host.trim();
        boolean local = resolvedHost.isEmpty() || LOCAL_SMTP_HOSTS.contains(resolvedHost.toLowerCase(Locale.ROOT));
        boolean prod = Arrays.asList(activeProfiles).contains("prod");

        if (local) {
            if (prod) {
                log.error("SMTP is pointed at '{}' while the 'prod' profile is active: outgoing emails "
                        + "(password reset, MFA, verification) will be captured locally and NEVER delivered. "
                        + "Set SMTP_HOST/SMTP_PORT/SMTP_USERNAME/SMTP_PASSWORD/SMTP_FROM to a real SMTP server.",
                        resolvedHost.isEmpty() ? "<unset>" : resolvedHost);
            } else {
                log.info("Development SMTP capture active at {} (emails are not delivered to real inboxes)", resolvedHost);
            }
            return;
        }

        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new IllegalStateException("SMTP_HOST='" + resolvedHost
                    + "' is an external server but SMTP_USERNAME/SMTP_PASSWORD are missing. "
                    + "Refusing to start: outbound email would fail at runtime.");
        }
        if (!StringUtils.hasText(from)) {
            throw new IllegalStateException("SMTP_HOST='" + resolvedHost
                    + "' is an external server but SMTP_FROM is empty. "
                    + "Refusing to start: servers such as Gmail reject mail without a From address.");
        }
        if (!smtpAuth) {
            throw new IllegalStateException("SMTP_HOST='" + resolvedHost
                    + "' is an external server but spring.mail SMTP auth is disabled. "
                    + "Refusing to start: set SMTP_AUTH=true.");
        }
        log.info("Outbound SMTP configured towards {}:{} (from={}, auth=true, profiles={})",
                resolvedHost, port == null ? "?" : port, from, String.join(",", activeProfiles));
    }
}
