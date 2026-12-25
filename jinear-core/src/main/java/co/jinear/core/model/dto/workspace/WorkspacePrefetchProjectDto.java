package co.jinear.core.model.dto.workspace;

import co.jinear.core.model.response.project.ProjectMemberListingResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
public class WorkspacePrefetchProjectDto {

    private String projectId;
    private TaskListingPaginatedResponse tasks;
    private ProjectWorkflowStatusListingResponse workflowStatuses;
    @Nullable
    private TaskPaginatedMediaResponse taskMedia;
    private ProjectMemberListingResponse members;
    private TopicSearchResponse topics;
    private TaskCustomFieldListingResponse workspaceAndProjectCustomFieldsCombined;
}
