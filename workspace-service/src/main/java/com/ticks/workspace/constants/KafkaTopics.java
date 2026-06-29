package com.ticks.workspace.constants;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String WORKSPACE_EVENTS = "workspace-events";
    public static final String WORKSPACE_MEMBER_JOINED = "workspace.member.joined";
    public static final String WORKSPACE_MEMBER_REMOVED = "workspace.member.removed";
    public static final String TASK_ASSIGNED = "task.assigned";
    public static final String TASK_UPDATED = "task.updated";
    public static final String CALENDAR_EVENT_INVITED = "calendar-event.invited";
    public static final String CALENDAR_EVENT_REMINDER = "calendar-event.reminder";
}
