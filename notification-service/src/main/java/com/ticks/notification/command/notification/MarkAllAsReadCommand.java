package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.MarkAllAsReadInput;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class MarkAllAsReadCommand extends CommandExecutor<MarkAllAsReadInput, Void> {

    private final NotificationService notificationService;

    public MarkAllAsReadCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected Void onExecute(MarkAllAsReadInput input) {
        notificationService.markAllAsRead(input.userId());
        return null;
    }
}
