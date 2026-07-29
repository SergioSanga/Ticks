package com.ticks.auth.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageManagerTest {

    @Mock
    private MessageSource messageSource;

    private MessageManager messageManager;

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void getMessage_returnsMessage_whenKeyExists() {
        messageManager = new MessageManager(messageSource);
        when(messageSource.getMessage("error.auth.invalid_credentials", null, "error.auth.invalid_credentials", Locale.getDefault()))
                .thenReturn("Invalid email or password");

        String result = messageManager.getMessage("error.auth.invalid_credentials");

        assertThat(result).isEqualTo("Invalid email or password");
    }

    @Test
    void getMessage_returnsSpanish_whenSpanishLocale() {
        messageManager = new MessageManager(messageSource);
        LocaleContextHolder.setLocale(new Locale("es"));
        when(messageSource.getMessage("error.auth.invalid_credentials", null, "error.auth.invalid_credentials", new Locale("es")))
                .thenReturn("Correo electrónico o contraseña inválidos");

        String result = messageManager.getMessage("error.auth.invalid_credentials");

        assertThat(result).isEqualTo("Correo electrónico o contraseña inválidos");
    }

    @Test
    void getMessage_returnsKey_whenKeyNotFound() {
        messageManager = new MessageManager(messageSource);
        when(messageSource.getMessage("unknown.key", null, "unknown.key", Locale.getDefault()))
                .thenReturn("unknown.key");

        String result = messageManager.getMessage("unknown.key");

        assertThat(result).isEqualTo("unknown.key");
    }

    @Test
    void getMessage_returnsFormatted_whenArgsProvided() {
        messageManager = new MessageManager(messageSource);
        when(messageSource.getMessage("error.duplicate.username", new Object[]{"john_doe"}, "error.duplicate.username", Locale.getDefault()))
                .thenReturn("Username already exists: john_doe");

        String result = messageManager.getMessage("error.duplicate.username", "john_doe");

        assertThat(result).isEqualTo("Username already exists: john_doe");
    }

    @Test
    void getMessage_withoutArgs_returnsMessage() {
        messageManager = new MessageManager(messageSource);
        when(messageSource.getMessage("error.internal", null, "error.internal", Locale.getDefault()))
                .thenReturn("An unexpected error occurred");

        String result = messageManager.getMessage("error.internal");

        assertThat(result).isEqualTo("An unexpected error occurred");
    }
}
