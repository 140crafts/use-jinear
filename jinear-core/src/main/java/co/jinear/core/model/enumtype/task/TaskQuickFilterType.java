package co.jinear.core.model.enumtype.task;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public enum TaskQuickFilterType {
    USER_DEFINED(0, null, List.of()),
    THIS_WEEK(1, TaskQuickFilterRelativeTimespan.THIS_WEEK, List.of()),
    THIS_MONTH(2, TaskQuickFilterRelativeTimespan.THIS_MONTH, List.of()),
    ACTIVE(3, null, List.of(ProjectWorkflowStateGroup.NOT_STARTED, ProjectWorkflowStateGroup.STARTED)),
    UNDONE(4, null, List.of(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.NOT_STARTED, ProjectWorkflowStateGroup.STARTED)),
    BACKLOG(5, null, List.of(ProjectWorkflowStateGroup.BACKLOG)),
    ARCHIVED(6, null, List.of(ProjectWorkflowStateGroup.COMPLETED, ProjectWorkflowStateGroup.CANCELLED));

    private final int value;
    private final TaskQuickFilterRelativeTimespan relativeTimespan;
    private final List<ProjectWorkflowStateGroup> workflowStateGroups;
}
