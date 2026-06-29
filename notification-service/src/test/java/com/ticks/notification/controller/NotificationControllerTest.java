package com.ticks.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.notification.command.notification.CreateNotificationCommand;
import com.ticks.notification.command.notification.DeleteNotificationCommand;
import com.ticks.notification.command.notification.GetNotificationCommand;
import com.ticks.notification.command.notification.GetUnreadCountCommand;
import com.ticks.notification.command.notification.GetUserNotificationsCommand;
import com.ticks.notification.command.notification.MarkAllAsReadCommand;
import com.ticks.notification.command.notification.MarkAsReadCommand;
import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.dto.request.NotificationCreateRequestDto;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.i18n.MessageManager;
import com.ticks.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser
@ActiveProfiles("test")
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CreateNotificationCommand createNotificationCommand;

    @MockBean
    private GetNotificationCommand getNotificationCommand;

    @MockBean
    private GetUserNotificationsCommand getUserNotificationsCommand;

    @MockBean
    private MarkAsReadCommand markAsReadCommand;

    @MockBean
    private MarkAllAsReadCommand markAllAsReadCommand;

    @MockBean
    private DeleteNotificationCommand deleteNotificationCommand;

    @MockBean
    private GetUnreadCountCommand getUnreadCountCommand;

    @MockBean
    private MessageManager messageManager;

    @MockBean
    private NotificationRepository notificationRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private final UUID userId = UUID.randomUUID();
    private final UUID notificationId = UUID.randomUUID();

    @Test
    void createNotification_returnsCreated() throws Exception {
        NotificationCreateRequestDto request = new NotificationCreateRequestDto(
                NotificationTypeEnum.MESSAGE,
                "Test Title",
                "Test Message",
                LinkTypeEnum.CHANNEL,
                UUID.randomUUID(),
                UUID.randomUUID()
        );

        NotificationResponseDto response = new NotificationResponseDto(
                notificationId, userId, request.workspaceId(),
                request.type(), request.title(), request.message(),
                request.linkType(), request.linkId(),
                false, null, LocalDateTime.now(), LocalDateTime.now()
        );

        when(createNotificationCommand.execute(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/notifications")
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notificationId.toString()))
                .andExpect(jsonPath("$.title").value("Test Title"))
                .andExpect(jsonPath("$.read").value(false));
    }

    @Test
    void getNotification_returnsOk() throws Exception {
        NotificationResponseDto response = new NotificationResponseDto(
                notificationId, userId, UUID.randomUUID(),
                NotificationTypeEnum.MESSAGE, "Title", "Message",
                LinkTypeEnum.CHANNEL, UUID.randomUUID(),
                false, null, LocalDateTime.now(), LocalDateTime.now()
        );

        when(getNotificationCommand.execute(any())).thenReturn(response);

        mockMvc.perform(get("/api/v1/notifications/" + notificationId)
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(notificationId.toString()));
    }

    @Test
    void markAsRead_returnsOk() throws Exception {
        NotificationResponseDto response = new NotificationResponseDto(
                notificationId, userId, UUID.randomUUID(),
                NotificationTypeEnum.MESSAGE, "Title", "Message",
                LinkTypeEnum.CHANNEL, UUID.randomUUID(),
                true, LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(markAsReadCommand.execute(any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/notifications/" + notificationId + "/read")
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
    }

    @Test
    void markAllAsRead_returnsNoContent() throws Exception {
        doNothing().when(markAllAsReadCommand).execute(any());

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteNotification_returnsNoContent() throws Exception {
        doNothing().when(deleteNotificationCommand).execute(any());

        mockMvc.perform(delete("/api/v1/notifications/" + notificationId)
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isNoContent());
    }

    @Test
    void getUnreadCount_returnsCount() throws Exception {
        when(getUnreadCountCommand.execute(any())).thenReturn(5L);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5));
    }

    @Test
    void findAll_returnsPage() throws Exception {
        NotificationResponseDto response = new NotificationResponseDto(
                notificationId, userId, UUID.randomUUID(),
                NotificationTypeEnum.MESSAGE, "Title", "Message",
                LinkTypeEnum.CHANNEL, UUID.randomUUID(),
                false, null, LocalDateTime.now(), LocalDateTime.now()
        );

        Page<NotificationResponseDto> page = new PageImpl<>(List.of(response));
        when(getUserNotificationsCommand.execute(any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/notifications")
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(notificationId.toString()));
    }
}
