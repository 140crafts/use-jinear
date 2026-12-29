package co.jinear.core.model.request.task;

import co.jinear.core.model.dto.calendar.TaskExternalCalendarFilterDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.BaseRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldFilterRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.ZonedDateTime;
import java.util.List;

import static co.jinear.core.model.enumtype.FilterSort.IDATE_DESC;

@Getter
@Setter
@ToString
public class TaskFilterRequest extends BaseRequest {

    private static final String TASK_TAG_PATTERN = "^[A-Za-z0-9_.-]+-\\d{1,9}$";

    @Nullable
    private Integer page = 0;
    @Min(1)
    @Max(250)
    @Nullable
    private Integer size = 250;
    @NotBlank
    private String workspaceId;
    @Nullable
    private List<String> projectIdList;
    @Nullable
    private List<String> excludingProjectIdList;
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
    @Nullable
    private FilterSort sort = IDATE_DESC;
    @Nullable
    private List<TaskExternalCalendarFilterDto> externalCalendarList;
    @Nullable
    private List<String> taskboardIds;
    @Size(max = 250)
    @Nullable
    private List<@NotNull @Pattern(regexp = TASK_TAG_PATTERN) String> taskTags;
    @Size(max = 50)
    @Nullable
    private List<@NotNull @Valid TaskCustomFieldFilterRequest> customFieldFilters;
}
