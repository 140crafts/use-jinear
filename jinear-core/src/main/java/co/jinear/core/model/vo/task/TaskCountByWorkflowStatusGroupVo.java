package co.jinear.core.model.vo.task;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskCountByWorkflowStatusGroupVo {

    private ProjectWorkflowStateGroup workflowStateGroup;
    private Long taskCount;

    public TaskCountByWorkflowStatusGroupVo() {
    }

    public TaskCountByWorkflowStatusGroupVo(ProjectWorkflowStateGroup workflowStateGroup, Long taskCount) {
        this.workflowStateGroup = workflowStateGroup;
        this.taskCount = taskCount;
    }
}
