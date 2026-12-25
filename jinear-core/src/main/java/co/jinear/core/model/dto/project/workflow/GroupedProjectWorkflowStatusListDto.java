package co.jinear.core.model.dto.project.workflow;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.List;

@Getter
@Setter
public class GroupedProjectWorkflowStatusListDto {
    private HashMap<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> groupedProjectWorkflowStatuses;
}
