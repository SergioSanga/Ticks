package com.ticks.message.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class CreateMessageRequestDtoTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("accepts a message with text and no attachments")
    void acceptsTextOnly() {
        var request = new CreateMessageRequestDto("hello", null, null, null);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("accepts a message with attachments and no text")
    void acceptsAttachmentsOnly() {
        var request = new CreateMessageRequestDto(null, null, null, List.of(UUID.randomUUID()));
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("accepts a message with blank text and attachments")
    void acceptsBlankTextWithAttachments() {
        var request = new CreateMessageRequestDto("   ", null, null, List.of(UUID.randomUUID()));
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("rejects a message with neither text nor attachments")
    void rejectsEmptyMessage() {
        var request = new CreateMessageRequestDto("  ", null, null, List.of());
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("contentOrAttachmentPresent");
    }

    @Test
    @DisplayName("rejects more than ten attachments")
    void rejectsTooManyAttachments() {
        List<UUID> ids = IntStream.range(0, 11).mapToObj(i -> UUID.randomUUID()).toList();
        var request = new CreateMessageRequestDto("hello", null, null, ids);
        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("fileItemIds");
    }
}
