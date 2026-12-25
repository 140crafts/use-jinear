package co.jinear.core.model.dto.account;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.topic.TopicDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class AccountContextProjectDto {

    private ProjectMemberDto membership;
    private List<ProjectWorkflowStatusDto> workflowStatuses;
    private List<TopicDto> topics;
    private List<TaskCustomFieldDto> workspaceAndProjectCustomFieldsCombined;
}
