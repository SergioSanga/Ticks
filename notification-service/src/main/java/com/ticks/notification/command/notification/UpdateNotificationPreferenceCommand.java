package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.UpdateNotificationPreferenceInput;
import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import com.ticks.notification.service.NotificationPreferenceService;
import org.springframework.stereotype.Service;

@Service
public class UpdateNotificationPreferenceCommand extends CommandExecutor<UpdateNotificationPreferenceInput, NotificationPreferenceResponseDto> {

    private final NotificationPreferenceService service;

    public UpdateNotificationPreferenceCommand(NotificationPreferenceService service) {
        this.service = service;
    }

    @Override
    protected NotificationPreferenceResponseDto onExecute(UpdateNotificationPreferenceInput input) {
        return service.update(input.userId(), input.workspaceId(), input.notifyOnReplies(), input.soundEnabled());
    }
}
