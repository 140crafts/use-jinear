package co.jinear.core.model.request.task;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.BaseRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldFilterRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskBoardEntryFilterRequest extends BaseRequest {

    @Nullable
    private List<String> topicIds;
    @Nullable
    private List<String> ownerIds;
    @Nullable
    private List<String> assigneeIds;
    @Nullable
    private List<String> collaboratorIds;
    @Nullable
    private List<String> workflowStatusIdList;
    @Nullable
    private List<ProjectWorkflowStateGroup> workflowStateGroups;
    @Nullable
    private ZonedDateTime timespanStart;
    @Nullable
    private ZonedDateTime timespanEnd;
    @Size(max = 50)
    @Nullable
    private List<@NotNull @Valid TaskCustomFieldFilterRequest> customFieldFilters;
}
