package com.ticks.message.command.message.dm;

import com.ticks.message.command.input.GetDmMessagesInput;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.service.DirectMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetDmMessagesCommandTest {

    @Mock
    private DirectMessageService directMessageService;

    private GetDmMessagesCommand command;

    @BeforeEach
    void setUp() {
        command = new GetDmMessagesCommand(directMessageService);
    }

    @Test
    void executeDelegatesGetMessagesToService() {
        UUID dmId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        List<DmMessageResponseDto> expected = List.of(
            new DmMessageResponseDto(UUID.randomUUID(), dmId, workspaceId, requesterId, UUID.randomUUID(),
                "Hello", MessageTypeEnum.TEXT, false, now, now)
        );

        when(directMessageService.getMessages(dmId, requesterId)).thenReturn(expected);

        List<DmMessageResponseDto> result = command.execute(new GetDmMessagesInput(dmId, requesterId));

        assertThat(result).isSameAs(expected);
        verify(directMessageService).getMessages(dmId, requesterId);
    }
}
