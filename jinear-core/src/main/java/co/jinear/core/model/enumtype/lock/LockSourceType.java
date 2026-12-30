package co.jinear.core.model.enumtype.lock;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.concurrent.TimeUnit;

@Getter
@AllArgsConstructor
public enum LockSourceType {
    BALANCE("balance", 1, TimeUnit.HOURS),
    TOPIC_TASK_INIT("topic-task-init", 10, TimeUnit.SECONDS),
    PROJECT_TASK_INIT("project-task-init", 10, TimeUnit.SECONDS),
    PROJECT_WORKFLOW_STATUS("project-workflow-status", 10, TimeUnit.SECONDS),
    PROJECT_MEMBERSHIP_ORDERS_OF_ACCOUNT("project-membership:orders-of-account", 10, TimeUnit.SECONDS),
    ACCOUNT_PASSWORD_RESET("account:password-reset", 10, TimeUnit.SECONDS),
    ACCOUNT_CONFIRM_EMAIL_MAIL("account:confirm-email-mail", 5, TimeUnit.MINUTES),
    TASK_BOARD_EDIT("task-board:edit", 5, TimeUnit.SECONDS),
    REMINDER_JOB_PROCESS("reminder-job:process", 15, TimeUnit.MINUTES),
    CONVERSATION_INIT("conversation-init", 20, TimeUnit.SECONDS),
    CONVERSATION("conversation", 20, TimeUnit.SECONDS),
    MATERIAL_ACCESS_UPDATE("material:access-update", 30, TimeUnit.SECONDS),
    TASK_FTS_REFRESH("task-fts:refresh", 10, TimeUnit.MINUTES),
    NOTE_FTS_REFRESH("note-fts:refresh", 10, TimeUnit.MINUTES),
    MATERIAL_FTS_REFRESH("material-fts:refresh", 10, TimeUnit.MINUTES),
    NOTE_MENTION_NOTIFY("note-mention:notify", 10, TimeUnit.MINUTES),
    PENDING_TASK_NOTIFICATION_SEND("pending-task-notification:send", 10, TimeUnit.MINUTES),
    RICH_TEXT_SYNC("rich-text:sync", 30, TimeUnit.SECONDS),
    NOTE_INIT("note:init", 30, TimeUnit.SECONDS),
    NOTE_UPDATE("note:update", 30, TimeUnit.SECONDS),
    MANAGEMENT_ADMIN_ACCOUNT_SYNC("management:admin-account:sync", 30, TimeUnit.SECONDS),
    TASK_CUSTOM_FIELD_DEFINITIONS_OF_WORKSPACE("task-custom-field:definitions-of-workspace", 10, TimeUnit.SECONDS),
    TASK_CUSTOM_FIELD_OPTIONS_OF_FIELD("task-custom-field:options-of-field", 10, TimeUnit.SECONDS),
    TASK_CUSTOM_FIELD_VALUES_OF_TASK("task-custom-field:values-of-task", 10, TimeUnit.SECONDS),
    TASK_QUICK_FILTERS_OF_PROJECT("task-quick-filter:filters-of-project", 10, TimeUnit.SECONDS);

    private final String key;
    private final int ttl;
    private final TimeUnit timeUnit;
}
