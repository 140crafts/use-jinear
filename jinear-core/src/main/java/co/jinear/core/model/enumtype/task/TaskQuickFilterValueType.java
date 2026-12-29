package co.jinear.core.model.enumtype.task;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskQuickFilterValueType {
    TOPIC(0),
    OWNER(1),
    ASSIGNEE(2),
    COLLABORATOR(3),
    WORKFLOW_STATUS(4),
    WORKFLOW_STATE_GROUP(5),
    TIMESPAN(6),
    CUSTOM_FIELD(7);

    private final int value;
}
