package co.jinear.core.model.dto.task;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.ZonedDateTime;

@Getter
@Setter
@Builder
@ToString(callSuper = true)
public class TaskSearchResultDto extends BaseDto {
    private String taskId;
    private String topicId;
    private String workspaceId;
    private String projectId;
    private String ownerId;
    private String workflowStatusId;
    private String assignedTo;
    private ZonedDateTime assignedDate;
    private ZonedDateTime dueDate;
    private Boolean hasPreciseAssignedDate;
    private Boolean hasPreciseDueDate;
    private Integer projectTagNo;
    private Integer topicTagNo;
    private String title;
    private String projectTag;
    private String workflowStateName;
    private ProjectWorkflowStateGroup workflowStateGroup;
}
