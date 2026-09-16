package com.ticks.message.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.ticks.message.command.input.GetMessageInput;
import com.ticks.message.command.message.GetMessageCommand;
import com.ticks.message.dto.response.LinkPreviewResponseDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.service.preview.LinkPreviewService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class LinkPreviewControllerTest {
    private final GetMessageCommand messages = mock(GetMessageCommand.class);
    private final LinkPreviewService previews = mock(LinkPreviewService.class);
    private final LinkPreviewController controller = new LinkPreviewController(messages, previews);
    private final UUID conversation = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();

    @Test
    void checksAccessBeforeStartingPreviewWork() {
        when(messages.execute(new GetMessageInput(conversation, messageId, user)))
                .thenThrow(new AccessDeniedException("denied"));
        assertThrows(AccessDeniedException.class, () -> controller.list(conversation, messageId, user));
        verifyNoInteractions(previews);
    }

    @Test
    void ignoresDeletedMessages() {
        MessageResponseDto message = mock(MessageResponseDto.class);
        when(message.contentDeleted()).thenReturn(true);
        when(messages.execute(new GetMessageInput(conversation, messageId, user))).thenReturn(message);
        assertTrue(controller.list(conversation, messageId, user).join().getBody().isEmpty());
        verifyNoInteractions(previews);
    }

    @Test
    void servesAsyncResponseFromAuthorizedMessageContent() throws Exception {
        MessageResponseDto message = mock(MessageResponseDto.class);
        when(message.content()).thenReturn("https://example.com");
        when(messages.execute(new GetMessageInput(conversation, messageId, user))).thenReturn(message);
        var pending = new CompletableFuture<List<LinkPreviewResponseDto>>();
        when(previews.previews(message.content())).thenReturn(pending);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var result = mvc.perform(get("/api/v1/conversations/{conversation}/messages/{message}/link-previews", conversation, messageId)
                .header("X-User-Id", user)).andExpect(request().asyncStarted()).andReturn();
        pending.complete(List.of(new LinkPreviewResponseDto("https://example.com", "Title", "Description", null)));
        mvc.perform(asyncDispatch(result)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$[0].title").value("Title"));
    }
}
