package co.jinear.core.model.enumtype.project;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectWorkflowStateGroup {
    BACKLOG(1),
    NOT_STARTED(2),
    STARTED(3),
    COMPLETED(4),
    CANCELLED(5);

    private final int value;
}
