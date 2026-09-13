package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.GetNotificationPreferenceInput;
import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import com.ticks.notification.service.NotificationPreferenceService;
import org.springframework.stereotype.Service;

@Service
public class GetNotificationPreferenceCommand extends CommandExecutor<GetNotificationPreferenceInput, NotificationPreferenceResponseDto> {

    private final NotificationPreferenceService service;

    public GetNotificationPreferenceCommand(NotificationPreferenceService service) {
        this.service = service;
    }

    @Override
    protected NotificationPreferenceResponseDto onExecute(GetNotificationPreferenceInput input) {
        return service.get(input.userId(), input.workspaceId());
    }
}
