package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.GetUserNotificationsInput;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

@Service
public class GetUserNotificationsCommand extends CommandExecutor<GetUserNotificationsInput, Page<NotificationResponseDto>> {

    private final NotificationService notificationService;

    public GetUserNotificationsCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected Page<NotificationResponseDto> onExecute(GetUserNotificationsInput input) {
        return notificationService.findAllByUser(input.userId(), input.pageable(), input.unread());
    }
}
