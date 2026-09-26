package com.ticks.notification.controller;

import com.ticks.notification.command.notification.GetNotificationPreferenceCommand;
import com.ticks.notification.command.notification.UpdateNotificationPreferenceCommand;
import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import com.ticks.notification.i18n.MessageManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationPreferenceController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser
@ActiveProfiles("test")
class NotificationPreferenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GetNotificationPreferenceCommand getNotificationPreferenceCommand;

    @MockBean
    private UpdateNotificationPreferenceCommand updateNotificationPreferenceCommand;

    @MockBean
    private MessageManager messageManager;

    private final UUID userId = UUID.randomUUID();
    private final UUID workspaceId = UUID.randomUUID();

    @Test
    void getPreference_returnsOkWithUserIdFromHeader() throws Exception {
        NotificationPreferenceResponseDto response =
                new NotificationPreferenceResponseDto(workspaceId, true, true);
        when(getNotificationPreferenceCommand.execute(any())).thenReturn(response);

        mockMvc.perform(get("/api/v1/notifications/preferences/" + workspaceId)
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceId").value(workspaceId.toString()))
                .andExpect(jsonPath("$.notifyOnReplies").value(true))
                .andExpect(jsonPath("$.soundEnabled").value(true));
    }

    @Test
    void updatePreference_returnsUpdatedDto() throws Exception {
        NotificationPreferenceResponseDto response =
                new NotificationPreferenceResponseDto(workspaceId, false, false);
        when(updateNotificationPreferenceCommand.execute(any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/notifications/preferences/" + workspaceId)
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notifyOnReplies\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceId").value(workspaceId.toString()))
                .andExpect(jsonPath("$.notifyOnReplies").value(false))
                .andExpect(jsonPath("$.soundEnabled").value(false));
    }

    @Test
    void updatePreference_partialBodyWithOnlySoundEnabled() throws Exception {
        NotificationPreferenceResponseDto response =
                new NotificationPreferenceResponseDto(workspaceId, true, false);
        when(updateNotificationPreferenceCommand.execute(any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/notifications/preferences/" + workspaceId)
                        .header(SecurityConstants.USER_ID_HEADER, userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"soundEnabled\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifyOnReplies").value(true))
                .andExpect(jsonPath("$.soundEnabled").value(false));
    }
}
