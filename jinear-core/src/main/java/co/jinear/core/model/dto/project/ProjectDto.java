package co.jinear.core.model.dto.project;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Set;

@Getter
@Setter
@ToString(callSuper = true)
public class ProjectDto extends BaseDto {
    private String projectId;
    private String workspaceId;
    private String workspaceUsername;
    private String name;
    private String username;
    private String tag;
    private ProjectVisibilityType visibility;
    private ProjectJoinMethodType joinMethod;
    private ProjectTaskVisibilityType taskVisibility;
    private ProjectStateType projectState;
    private Set<ProjectWorkflowStatusDto> workflowStatuses;
}
