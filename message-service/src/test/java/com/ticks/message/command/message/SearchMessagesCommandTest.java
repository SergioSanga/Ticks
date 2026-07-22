package com.ticks.message.command.message;

import com.ticks.message.command.input.SearchMessagesInput;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.service.MessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchMessagesCommandTest {

    @Mock
    private MessageService messageService;

    private SearchMessagesCommand command;

    @BeforeEach
    void setUp() {
        command = new SearchMessagesCommand(messageService);
    }

    @Test
    void executeDelegatesSearchToService() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        String query = "hello";
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        Pageable pageable = PageRequest.of(0, 20);
        LocalDateTime now = LocalDateTime.now();

        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(messageService.searchMessages(channelId, userId, query, from, to, null, pageable)).thenReturn(expected);

        Page<MessageResponseDto> result = command.execute(new SearchMessagesInput(channelId, userId, query, from, to, null, pageable));

        assertThat(result).isSameAs(expected);
        verify(messageService).searchMessages(channelId, userId, query, from, to, null, pageable);
    }

    @Test
    void executeWithAuthorMeFiltersToCurrentUser() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        String query = "hello";
        Pageable pageable = PageRequest.of(0, 20);
        LocalDateTime now = LocalDateTime.now();

        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(messageService.searchMessages(channelId, userId, query, null, null, userId, pageable)).thenReturn(expected);

        Page<MessageResponseDto> result = command.execute(new SearchMessagesInput(channelId, userId, query, null, null, userId, pageable));

        assertThat(result).isSameAs(expected);
        verify(messageService).searchMessages(channelId, userId, query, null, null, userId, pageable);
    }

    @Test
    void executeWithoutDateFiltersSearchesAllDates() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        String query = "hello";
        Pageable pageable = PageRequest.of(0, 20);
        LocalDateTime now = LocalDateTime.now();

        Page<MessageResponseDto> expected = new PageImpl<>(List.of(
            new MessageResponseDto(UUID.randomUUID(), channelId, workspaceId, userId,
                null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL)
        ));

        when(messageService.searchMessages(channelId, userId, query, null, null, null, pageable)).thenReturn(expected);

        Page<MessageResponseDto> result = command.execute(new SearchMessagesInput(channelId, userId, query, null, null, null, pageable));

        assertThat(result).isSameAs(expected);
    }

    @Test
    void executeThrowsWhenToIsBeforeFrom() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDate from = LocalDate.of(2026, 6, 30);
        LocalDate to = LocalDate.of(2026, 1, 1);
        Pageable pageable = PageRequest.of(0, 20);

        assertThatThrownBy(() -> command.execute(
            new SearchMessagesInput(channelId, userId, "hello", from, to, null, pageable)))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("error.message.search.invalid_date_range");
    }
}
