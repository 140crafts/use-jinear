package co.jinear.core.model.dto.task.quickfilter;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskQuickFilterCriteriaDto {

    private List<String> topicIds;
    private List<String> ownerIds;
    private Boolean ownersIncludeCurrentAccount;
    private List<String> assigneeIds;
    private Boolean assigneesIncludeCurrentAccount;
    private List<String> collaboratorIds;
    private Boolean collaboratorsIncludeCurrentAccount;
    private List<String> workflowStatusIds;
    private List<ProjectWorkflowStateGroup> workflowStateGroups;
    @Nullable
    private TaskQuickFilterRelativeTimespan relativeTimespan;
    @Nullable
    private ZonedDateTime timespanStart;
    @Nullable
    private ZonedDateTime timespanEnd;
    private List<TaskQuickFilterCustomFieldFilterDto> customFieldFilters;
}
