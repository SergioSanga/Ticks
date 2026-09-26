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
    private final boolean allowLocalSmtp;
    private final String frontendUrl;

    public SmtpConfigValidator(
            MailProperties mailProperties,
            Environment environment,
            @Value("${SMTP_FROM:${application.email.from:}}") String from,
            @Value("${spring.mail.properties.mail.smtp.auth:false}") boolean smtpAuth,
            @Value("${ALLOW_LOCAL_SMTP:false}") boolean allowLocalSmtp,
            @Value("${application.email-verification.frontend-url:}") String frontendUrl
    ) {
        this.mailProperties = mailProperties;
        this.environment = environment;
        this.from = from;
        this.smtpAuth = smtpAuth;
        this.allowLocalSmtp = allowLocalSmtp;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void afterPropertiesSet() {
        validate(mailProperties.getHost(), mailProperties.getPort(), mailProperties.getUsername(),
                mailProperties.getPassword(), from, smtpAuth, environment.getActiveProfiles(),
                allowLocalSmtp, frontendUrl);
    }

    static void validate(String host, Integer port, String username, String password, String from,
                         boolean smtpAuth, String[] activeProfiles, boolean allowLocalSmtp, String frontendUrl) {
        String resolvedHost = host == null ? "" : host.trim();
        boolean local = resolvedHost.isEmpty() || LOCAL_SMTP_HOSTS.contains(resolvedHost.toLowerCase(Locale.ROOT));
        boolean prod = Arrays.asList(activeProfiles).contains("prod");

        if (local) {
            if (prod && !allowLocalSmtp) {
                throw new IllegalStateException("SMTP_HOST='" + (resolvedHost.isEmpty() ? "<unset>" : resolvedHost)
                        + "' is a local capture box while the 'prod' profile is active. "
                        + "Refusing to start: verification, password reset and MFA emails would never be delivered. "
                        + "Set SMTP_HOST/SMTP_PORT/SMTP_USERNAME/SMTP_PASSWORD/SMTP_FROM to a real SMTP server, "
                        + "or set ALLOW_LOCAL_SMTP=true ONLY for local development.");
            }
            if (prod) {
                log.warn("Local SMTP capture '{}' accepted because ALLOW_LOCAL_SMTP=true (development only).", resolvedHost);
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
        if (prod && isLoopbackUrl(frontendUrl)) {
            throw new IllegalStateException("FRONTEND_URL='" + (frontendUrl == null ? "" : frontendUrl)
                    + "' points at a local address while the 'prod' profile is active. "
                    + "Refusing to start: verification/reset links would not reach the deployed frontend. "
                    + "Set FRONTEND_URL to the public frontend base URL.");
        }
        log.info("Outbound SMTP configured towards {}:{} (from={}, auth=true, profiles={})",
                resolvedHost, port == null ? "?" : port, from, String.join(",", activeProfiles));
    }

    private static boolean isLoopbackUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return true;
        }
        String lower = url.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://localhost") || lower.startsWith("https://localhost")
                || lower.startsWith("http://127.0.0.1") || lower.startsWith("https://127.0.0.1");
    }
}
