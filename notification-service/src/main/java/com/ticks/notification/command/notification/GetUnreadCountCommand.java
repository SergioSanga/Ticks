package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.GetUnreadCountInput;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class GetUnreadCountCommand extends CommandExecutor<GetUnreadCountInput, Long> {

    private final NotificationService notificationService;

    public GetUnreadCountCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected Long onExecute(GetUnreadCountInput input) {
        return notificationService.getUnreadCount(input.userId());
    }
}
